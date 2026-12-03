package com.techullurgy.howzapp.feature.profile.domain.impl.usecases

import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileError
import com.techullurgy.howzapp.feature.profile.domain.api.models.ProfileException
import com.techullurgy.howzapp.feature.profile.domain.api.models.SaveResult

/** [SaveResult] of a repository call: its failure's [ProfileError], or [ProfileError.Unknown]. */
internal inline fun <T> Result<T>.toSaveResult(onSuccess: (T) -> Unit = {}): SaveResult = fold(
    onSuccess = { onSuccess(it); SaveResult.Saved },
    onFailure = { SaveResult.Failed((it as? ProfileException)?.error ?: ProfileError.Unknown) },
)
