package io.appfactory.loomtag.platform

class PlatformComplexAdvisorClient : ComplexAdvisorRemoteClient {
    override val supportsByokRemote: Boolean = false

    override suspend fun askByokGemini(apiKey: String, prompt: String): Result<String> =
        Result.failure(UnsupportedOperationException("Remote advisor is disabled in FOSS builds."))
}
