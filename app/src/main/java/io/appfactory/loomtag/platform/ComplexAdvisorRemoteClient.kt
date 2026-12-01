package io.appfactory.loomtag.platform

interface ComplexAdvisorRemoteClient {
    val supportsByokRemote: Boolean

    suspend fun askByokGemini(apiKey: String, prompt: String): Result<String>
}
