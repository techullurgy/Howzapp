package com.techullurgy.howzapp.feature.profile.presentation.impl.common

import com.techullurgy.howzapp.feature.profile.domain.api.models.PrivacyAudience

internal val PrivacyAudience.label: String
    get() = when (this) {
        PrivacyAudience.EVERYONE -> "Everyone"
        PrivacyAudience.CONTACTS -> "My contacts"
        PrivacyAudience.NOBODY -> "Nobody"
    }
