package com.techullurgy.howzapp.base.network.system

import java.net.NetworkInterface
import kotlin.test.Test
import kotlin.test.assertEquals

class HasUsableNetworkInterfaceTest {

    @Test
    fun `when the machine's interfaces are read then the answer matches a direct check`() {
        val expected = NetworkInterface.getNetworkInterfaces().asSequence().any {
            it.isUp && !it.isLoopback && !it.isVirtual && it.inetAddresses.hasMoreElements()
        }
        assertEquals(expected, hasUsableNetworkInterface())
    }
}
