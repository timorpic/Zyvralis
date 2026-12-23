// Package core exposes the mihomo core to Android through gomobile.
//
// The Kotlin side owns the VpnService lifecycle: it creates the TUN interface,
// hands its file descriptor to StartTun, and implements Callbacks so the core
// can protect outbound sockets. Configuration, mode switching, proxy selection,
// latency tests, connections and logs are read and driven through the core's
// own RESTful API on 127.0.0.1, so this bridge stays limited to lifecycle.
package core

import (
	"bytes"
	"crypto/tls"
	"encoding/json"
	"errors"
	"net"
	"net/netip"
	"os"
	"path/filepath"
	"strings"
	"sync"
	"syscall"
	"time"

	"github.com/metacubex/mihomo/component/age"
	"github.com/metacubex/mihomo/component/dialer"
	"github.com/metacubex/mihomo/component/process"
	"github.com/metacubex/mihomo/constant"
	"github.com/metacubex/mihomo/dns"
	"github.com/metacubex/mihomo/hub/executor"
	"github.com/metacubex/mihomo/hub/route"
	"github.com/metacubex/mihomo/listener/config"
	"github.com/metacubex/mihomo/listener/sing_tun"
	"github.com/metacubex/mihomo/log"
	"github.com/metacubex/mihomo/tunnel"
)

// Callbacks is implemented by the Android VpnService.
type Callbacks interface {
	// Protect excludes a socket from the VPN so the core can reach the internet.
	Protect(fd int) bool
}

// LogSink receives core log lines while a subscription is active.
type LogSink interface {
	OnLog(level string, payload string)
}

type tunOptions struct {
	Stack      string `json:"stack"`
	Address    string `json:"address"`
	DNS        string `json:"dns"`
	MTU        uint32 `json:"mtu"`
	UDPTimeout int64  `json:"udpTimeout"`
}

// AppResolver maps a raw socket endpoint pair to the owning package. The cmfa
// build has no package list of its own, so the app supplies the lookup.
type AppResolver interface {
	ResolveApp(src, dst, network, host string) string
}

var (
	mu          sync.Mutex
	listener    *sing_tun.Listener
	logStop     chan struct{}
	appResolver AppResolver
)

// SetAppResolver installs the UID lookup used for process names and rules.
func SetAppResolver(resolver AppResolver) {
	appResolver = resolver
}

func resolvePackage(metadata *constant.Metadata) (string, error) {
	if appResolver == nil {
		return "", process.ErrPlatformNotSupport
	}
	src, dst := metadata.RawSrcAddr, metadata.RawDstAddr
	if src == nil {
		src = metadataAddr(metadata.SrcIP, metadata.SrcPort, metadata.NetWork)
	}
	if dst == nil {
		dst = metadataAddr(metadata.DstIP, metadata.DstPort, metadata.NetWork)
	}
	if src == nil || dst == nil {
		return "", process.ErrInvalidNetwork
	}
	pkg := appResolver.ResolveApp(src.String(), dst.String(), src.Network(), metadata.Host)
	if pkg == "" {
		return "", process.ErrNotFound
	}
	return pkg, nil
}

func metadataAddr(ip netip.Addr, port uint16, network constant.NetWork) net.Addr {
	if !ip.IsValid() || port == 0 {
		return nil
	}
	addrPort := netip.AddrPortFrom(ip.Unmap(), port)
	if network == constant.UDP {
		return net.UDPAddrFromAddrPort(addrPort)
	}
	return net.TCPAddrFromAddrPort(addrPort)
}

// StartTun loads the configuration at configPath and attaches the core to the
// TUN file descriptor owned by the caller. It returns an empty string on
// success, or an error message.
func StartTun(callbacks Callbacks, fd int, configPath, optionsJSON string) string {
	mu.Lock()
	defer mu.Unlock()

	if callbacks == nil {
		return "callbacks are required"
	}

	var options tunOptions
	if err := json.Unmarshal([]byte(optionsJSON), &options); err != nil {
		return "invalid tun options: " + err.Error()
	}

	process.DefaultPackageNameResolver = resolvePackage

	// tsnet keeps cached login state; a stale unauthorized node makes it ignore
	// the configured auth key. Force the key login whenever the profile has one.
	if content, err := os.ReadFile(configPath); err == nil &&
		bytes.Contains(content, []byte("auth-key")) {
		_ = os.Setenv("TSNET_FORCE_LOGIN", "1")
	}

	// Install the protect hook before parsing: parsing may fetch GeoIP data or
	// rule providers, and those sockets must bypass the TUN being created.
	dialer.DefaultSocketHook = func(network, address string, conn syscall.RawConn) error {
		var protected bool
		if err := conn.Control(func(socketFd uintptr) {
			protected = callbacks.Protect(int(socketFd))
		}); err != nil {
			return err
		}
		if !protected {
			return errors.New("protect socket failed")
		}
		return nil
	}

	useConfigHome(configPath)

	cfg, err := executor.ParseWithPath(configPath)
	if err != nil {
		dialer.DefaultSocketHook = nil
		return "parse config: " + err.Error()
	}

	executor.ApplyConfig(cfg, true)

	dupFd, err := syscall.Dup(fd)
	if err != nil {
		dialer.DefaultSocketHook = nil
		return "dup tun fd: " + err.Error()
	}

	// sing_tun takes ownership of dupFd once it reaches creation; on error it
	// closes it itself, so this must not close it again.
	tunListener, err := sing_tun.New(buildTunOptions(dupFd, options), tunnel.Tunnel)
	if err != nil {
		dialer.DefaultSocketHook = nil
		return "start tun: " + err.Error()
	}

	listener = tunListener
	return ""
}

// StopTun detaches the core from the TUN device.
func StopTun() {
	mu.Lock()
	defer mu.Unlock()
	closeTunLocked()
}

func closeTunLocked() {
	if listener != nil {
		_ = listener.Close()
		listener = nil
	}
	dialer.DefaultSocketHook = nil
}

// StartController starts the External Controller on addr with the given secret
// and, when tlsAddr is set, an additional TLS listener. It waits until the
// plain listener accepts connections. It returns an empty string on success or
// a message describing the failure.
func StartController(addr, secret, tlsAddr, certificate, privateKey, corsJSON string) string {
	// The cmfa build tag turns embed mode on by default; this app needs the
	// config patch/geo endpoints of the loopback controller.
	route.SetEmbedMode(false)
	var cors struct {
		AllowOrigins        []string `json:"allowOrigins"`
		AllowPrivateNetwork bool     `json:"allowPrivateNetwork"`
	}
	if corsJSON != "" {
		_ = json.Unmarshal([]byte(corsJSON), &cors)
	}
	route.ReCreateServer(&route.Config{
		Addr:        addr,
		TLSAddr:     tlsAddr,
		Certificate: certificate,
		PrivateKey:  privateKey,
		Secret:      secret,
		Cors: route.Cors{
			AllowOrigins:        cors.AllowOrigins,
			AllowPrivateNetwork: cors.AllowPrivateNetwork,
		},
	})

	deadline := time.Now().Add(2 * time.Second)
	for time.Now().Before(deadline) {
		conn, err := net.DialTimeout("tcp", addr, 150*time.Millisecond)
		if err == nil {
			_ = conn.Close()
			return ""
		}
		time.Sleep(50 * time.Millisecond)
	}
	return "external controller did not start on " + addr
}

// ReloadConfig replaces the running configuration without restarting the TUN.
func ReloadConfig(configPath string) string {
	useConfigHome(configPath)
	cfg, err := executor.ParseWithPath(configPath)
	if err != nil {
		return "parse config: " + err.Error()
	}
	executor.ApplyConfig(cfg, true)
	return ""
}

// ValidateConfig reports whether the file parses as a usable configuration.
func ValidateConfig(configPath string) string {
	useConfigHome(configPath)
	if _, err := executor.ParseWithPath(configPath); err != nil {
		return err.Error()
	}
	return ""
}

// SetSystemDNS feeds the device's resolver list to the cmfa build, which has no
// platform DNS lookup of its own. Call it before starting the tunnel.
func SetSystemDNS(serversJSON string) string {
	var servers []string
	if err := json.Unmarshal([]byte(serversJSON), &servers); err != nil {
		return "invalid dns list: " + err.Error()
	}
	// mihomo expects host:port entries; Android hands us bare addresses.
	hosts := make([]string, 0, len(servers))
	for _, server := range servers {
		server = strings.TrimSpace(server)
		if server == "" {
			continue
		}
		hosts = append(hosts, net.JoinHostPort(server, "53"))
	}
	dns.UpdateSystemDNS(hosts)
	return ""
}

// SetMode switches between rule, global and direct.
func SetMode(mode string) string {
	switch strings.ToLower(strings.TrimSpace(mode)) {
	case "rule":
		tunnel.SetMode(tunnel.Rule)
	case "global":
		tunnel.SetMode(tunnel.Global)
	case "direct":
		tunnel.SetMode(tunnel.Direct)
	default:
		return "unknown mode: " + mode
	}
	return ""
}

// Version reports the core version string.
func Version() string {
	return constant.Version
}

// GenerateAgeKey returns a JSON object with a fresh age key pair. When hybrid
// is true the key uses the mlkem768-x25519 recipient type.
func GenerateAgeKey(hybrid bool) string {
	var secretKey, publicKey string
	var err error
	if hybrid {
		secretKey, publicKey, err = age.GenHybridKeyPair()
	} else {
		secretKey, publicKey, err = age.GenX25519KeyPair()
	}
	if err != nil {
		payload, _ := json.Marshal(map[string]string{"error": err.Error()})
		return string(payload)
	}
	payload, _ := json.Marshal(map[string]string{
		"secretKey": secretKey,
		"publicKey": publicKey,
	})
	return string(payload)
}

// DecryptAge returns the plaintext of an age-armored file as JSON, so the
// Android side can merge overrides before handing the config to the core.
func DecryptAge(data, secretKey string) string {
	decrypted, err := age.DecryptBytes([]byte(data), secretKey)
	if err != nil {
		payload, _ := json.Marshal(map[string]string{"error": err.Error()})
		return string(payload)
	}
	payload, _ := json.Marshal(map[string]string{"data": string(decrypted)})
	return string(payload)
}

// AgePublicKey derives the recipient from an age secret key.
func AgePublicKey(secretKey string) string {
	keys, err := age.ToPublicKeys(secretKey)
	if err != nil {
		return "error: " + err.Error()
	}
	if len(keys) == 0 {
		return ""
	}
	return keys[0]
}

// ValidateTLSKeyPair reports whether the certificate and private key form a
// usable pair, so the app can avoid starting a TLS listener that would fail.
func ValidateTLSKeyPair(certPath, keyPath string) string {
	if certPath == "" || keyPath == "" {
		return "certificate or private key missing"
	}
	if _, err := tls.LoadX509KeyPair(certPath, keyPath); err != nil {
		return err.Error()
	}
	return ""
}

// SetAgeSecretKey installs the key used to decrypt age-armored configuration
// and provider files. An empty key clears it.
func SetAgeSecretKey(secretKey string) string {
	secretKey = strings.TrimSpace(secretKey)
	if secretKey == "" {
		age.SetGlobalSecretKeys()
		return ""
	}
	if err := age.VeritySecretKeys(secretKey); err != nil {
		return err.Error()
	}
	age.SetGlobalSecretKeys(secretKey)
	return ""
}

// SubscribeLogs forwards core log lines to the Android side until StopLogs.
func SubscribeLogs(sink LogSink) {
	mu.Lock()
	if logStop != nil {
		mu.Unlock()
		return
	}
	done := make(chan struct{})
	logStop = done
	mu.Unlock()

	subscription := log.Subscribe()
	go func() {
		defer log.UnSubscribe(subscription)
		for {
			select {
			case <-done:
				return
			case event, ok := <-subscription:
				if !ok {
					return
				}
				if sink != nil {
					sink.OnLog(event.LogLevel.String(), event.Payload)
				}
			}
		}
	}()
}

// StopLogs ends the log subscription started by SubscribeLogs.
func StopLogs() {
	mu.Lock()
	defer mu.Unlock()
	if logStop != nil {
		close(logStop)
		logStop = nil
	}
}

// Shutdown stops the core completely.
func Shutdown() {
	mu.Lock()
	defer mu.Unlock()
	closeTunLocked()
	// An empty controller config closes the previous listener and starts none.
	route.ReCreateServer(&route.Config{})
	executor.Shutdown()
}

// useConfigHome points mihomo's cache and Geo data at the app-private runtime
// directory; the default Android home path is not writable.
func useConfigHome(configPath string) {
	constant.SetHomeDir(filepath.Dir(configPath))
}

func buildTunOptions(fd int, options tunOptions) config.Tun {
	stack, ok := constant.StackTypeMapping[strings.ToLower(options.Stack)]
	if !ok {
		stack = constant.TunGvisor
	}

	var prefix4, prefix6 []netip.Prefix
	for _, item := range strings.Split(options.Address, ",") {
		item = strings.TrimSpace(item)
		if item == "" {
			continue
		}
		prefix, err := netip.ParsePrefix(item)
		if err != nil {
			continue
		}
		if prefix.Addr().Is4() {
			prefix4 = append(prefix4, prefix)
		} else {
			prefix6 = append(prefix6, prefix)
		}
	}

	var dnsHijack []string
	for _, item := range strings.Split(options.DNS, ",") {
		item = strings.TrimSpace(item)
		if item == "" {
			continue
		}
		dnsHijack = append(dnsHijack, net.JoinHostPort(item, "53"))
	}

	mtu := options.MTU
	if mtu == 0 {
		mtu = 9000
	}

	return config.Tun{
		Enable:              true,
		Device:              "zyvralis",
		Stack:               stack,
		DNSHijack:           dnsHijack,
		AutoRoute:           false,
		AutoDetectInterface: false,
		Inet4Address:        prefix4,
		Inet6Address:        prefix6,
		MTU:                 mtu,
		UDPTimeout:          options.UDPTimeout,
		FileDescriptor:      fd,
	}
}
