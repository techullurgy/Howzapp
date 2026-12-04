package com.techullurgy.howzapp.server.realtime.data.registry

import com.techullurgy.howzapp.server.platform.domain.Clock
import com.techullurgy.howzapp.server.realtime.data.local.InMemoryConnectionRegistry
import java.time.Duration

class InMemoryConnectionRegistryTest : ConnectionRegistryContract() {
    override fun newRegistry(aliveFor: Duration) = InMemoryConnectionRegistry(Clock.System, aliveFor)
}
