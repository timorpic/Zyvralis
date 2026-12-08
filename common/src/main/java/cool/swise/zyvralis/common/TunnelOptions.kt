package cool.swise.zyvralis.common

/** TUN stack passed to the core. */
object TunStack {
    const val System = "system"
    const val Gvisor = "gvisor"
    const val Mixed = "mixed"
}

/** How the VpnService decides which apps traverse the tunnel. */
object SplitTunnelMode {
    const val Off = "off"
    const val Only = "only"
    const val Bypass = "bypass"
}
