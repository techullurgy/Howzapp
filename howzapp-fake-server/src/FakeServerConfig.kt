package com.techullurgy.howzapp.fakeserver

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * Settings of the fake server. Every value can be set through an environment variable (see [fromEnvironment]).
 *
 * @property home folder that holds the sample media (`test-images`, `test-videos`, `test-audios`) and the
 *   `uploaded` folder for files sent through the upload flow.
 * @property publicBaseUrl base of the media/upload urls handed to clients; null = taken from each request's `Host`
 *   header, so the same server works for `localhost`, the Android emulator (`10.0.2.2`) and LAN devices.
 * @property signInCode the one-time code every sign-in accepts (`000000` always answers "expired", `999999` "too many attempts").
 * @property allowDevTokens accept `Authorization: Bearer dev-<userId>` (handy for curl and tests).
 * @property simulatePeers seeded users who are not connected deliver, read and answer messages and watch statuses.
 */
data class FakeServerConfig(
    val host: String = "0.0.0.0",
    val port: Int = 8080,
    val home: Path,
    val publicBaseUrl: String? = null,
    val signInCode: String = "123456",
    val accessTokenTtlMillis: Long = 60 * 60 * 1000L,
    val allowDevTokens: Boolean = true,
    val simulatePeers: Boolean = true,
    val peerDelayMillis: Long = 1_500L,
    val logRequests: Boolean = true,
) {
    companion object {
        fun fromEnvironment(env: Map<String, String> = System.getenv()): FakeServerConfig = FakeServerConfig(
            host = env["FAKE_SERVER_HOST"] ?: "0.0.0.0",
            port = env["FAKE_SERVER_PORT"]?.toIntOrNull() ?: 8080,
            home = env["FAKE_SERVER_HOME"]?.let { Paths.get(it) } ?: defaultHome(),
            publicBaseUrl = env["FAKE_SERVER_PUBLIC_URL"]?.trimEnd('/'),
            signInCode = env["FAKE_SERVER_SIGN_IN_CODE"] ?: "123456",
            accessTokenTtlMillis = (env["FAKE_SERVER_ACCESS_TOKEN_TTL_SECONDS"]?.toLongOrNull() ?: 3600L) * 1000L,
            allowDevTokens = env["FAKE_SERVER_DEV_TOKENS"]?.toBooleanStrictOrNull() ?: true,
            simulatePeers = env["FAKE_SERVER_SIMULATE_PEERS"]?.toBooleanStrictOrNull() ?: true,
            peerDelayMillis = env["FAKE_SERVER_PEER_DELAY_MILLIS"]?.toLongOrNull() ?: 1_500L,
        )

        /** The module folder when started from the repository root, otherwise the working directory. */
        private fun defaultHome(): Path {
            val cwd = Paths.get("").toAbsolutePath()
            val moduleDir = cwd.resolve("howzapp-fake-server")
            return if (Files.isDirectory(moduleDir)) moduleDir else cwd
        }
    }
}
