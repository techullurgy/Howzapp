package com.techullurgy.howzapp.feature.chats.presentation.impl.conversation.model

import androidx.compose.runtime.Immutable

@Immutable
sealed interface ListItem {
    val id: String

    @Immutable
    sealed interface Separator : ListItem {
        data class DateSeparator(val date: String) : Separator {
            override val id: String = "sep_date_$date"
        }

        data class UnreadMessagesSeparator(val count: Int) : Separator {
            override val id: String = "sep_unread"
        }

        data class Combined(
            val separators: List<Separator>
        ) : Separator {
            override val id: String = "sep_combined_${separators.joinToString("_") { it.id }}"
        }
    }

    @Immutable
    data class MessageListItem(
        val message: MessageUiItem,
    ) : ListItem {
        override val id: String
            get() = message.id
    }
}
