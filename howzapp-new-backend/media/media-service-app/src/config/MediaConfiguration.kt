package com.techullurgy.howzapp.server.media.config

import com.techullurgy.howzapp.server.media.controller.scheduling.UploadCleanupSchedule
import com.techullurgy.howzapp.server.media.data.s3.S3ObjectStorage
import com.techullurgy.howzapp.server.media.domain.model.UploadPolicy
import com.techullurgy.howzapp.server.media.domain.port.ObjectStorage
import com.techullurgy.howzapp.server.media.domain.usecase.UploadJanitor
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3AsyncClient
import software.amazon.awssdk.services.s3.S3Configuration
import software.amazon.awssdk.services.s3.presigner.S3Presigner

/** Wires the media ports: the upload rules, S3 (or a compatible store) and the clean-up schedule. */
@Configuration(proxyBeanMethods = false)
class MediaConfiguration {

    @Bean
    fun uploadPolicy(properties: MediaProperties) = UploadPolicy(
        maxBytes = properties.maxUploadBytes,
        urlValidFor = properties.urlValidFor,
        commitGrace = properties.commitGrace,
        maxOpenPerUser = properties.maxOpenPerUser,
    )

    @Bean
    fun s3Credentials(properties: MediaProperties): AwsCredentialsProvider =
        properties.staticAccessKeyId?.let { key ->
            StaticCredentialsProvider.create(AwsBasicCredentials.create(key, properties.staticSecretAccessKey))
        } ?: DefaultCredentialsProvider.builder().build()

    @Bean(destroyMethod = "close")
    fun s3Client(properties: MediaProperties, credentials: AwsCredentialsProvider): S3AsyncClient =
        S3AsyncClient.builder()
            .region(Region.of(properties.region))
            .credentialsProvider(credentials)
            .forcePathStyle(properties.pathStyle)
            .apply { properties.endpointUri?.let(::endpointOverride) }
            .build()

    @Bean(destroyMethod = "close")
    fun s3Presigner(properties: MediaProperties, credentials: AwsCredentialsProvider): S3Presigner =
        S3Presigner.builder()
            .region(Region.of(properties.region))
            .credentialsProvider(credentials)
            .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(properties.pathStyle).build())
            .apply { properties.endpointUri?.let(::endpointOverride) }
            .build()

    @Bean
    fun objectStorage(s3: S3AsyncClient, presigner: S3Presigner, properties: MediaProperties): ObjectStorage =
        S3ObjectStorage(s3, presigner, properties.bucket, properties.publicBaseUrl)

    @Bean
    fun uploadCleanupSchedule(janitor: UploadJanitor, properties: MediaProperties) =
        UploadCleanupSchedule(janitor, properties.cleanupInterval)
}
