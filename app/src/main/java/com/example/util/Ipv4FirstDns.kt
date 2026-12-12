package com.example.util

import okhttp3.Dns
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

object Ipv4FirstDns : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        return runCatching {
            val addresses = Dns.SYSTEM.lookup(hostname)
            val ipv4 = addresses.filterIsInstance<Inet4Address>()
            val ipv6 = addresses.filterIsInstance<Inet6Address>()
            if (ipv4.isNotEmpty()) {
                ipv4 + ipv6
            } else {
                addresses
            }
        }.getOrElse {
            Dns.SYSTEM.lookup(hostname)
        }
    }
}
