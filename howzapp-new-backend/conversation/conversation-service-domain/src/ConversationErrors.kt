package com.techullurgy.howzapp.server.conversation.domain

import com.techullurgy.howzapp.server.platform.domain.DomainException

class InvalidId(what: String) : DomainException.InvalidInput("Malformed $what id", "chat.id_invalid")

/** Also for conversations the actor is not in: their existence is not revealed. */
class ConversationNotFound : DomainException.NotFound("No such conversation", "chat.conversation_not_found")

class MessageNotFound : DomainException.NotFound("No such message", "chat.message_not_found")

class ParticipantNotFound : DomainException.NotFound("Not a member of this group", "chat.participant_not_found")

class UnknownUsers : DomainException.NotFound("Unknown user", "chat.user_not_found")

class NotAGroup : DomainException.RuleViolation("Only groups can do that", "chat.not_group")

class AdminsOnly : DomainException.Forbidden("Only group admins can do that", "chat.admin_only")

class SenderOnly : DomainException.Forbidden("Only the sender can do that", "chat.sender_only")

class CannotChatWithSelf : DomainException.RuleViolation("You can't start a chat with yourself", "chat.self")

class GroupFull : DomainException.RuleViolation("The group is full", "chat.group_full")

class MessageDeleted : DomainException.RuleViolation("The message was deleted", "chat.message_deleted")

class NotEditable : DomainException.RuleViolation("Only text messages can be edited", "chat.not_editable")

class NotAPoll : DomainException.RuleViolation("Not a poll", "chat.not_poll")

class InvalidMessage(reason: String) : DomainException.InvalidInput(reason, "chat.message_invalid")

class InvalidReply : DomainException.InvalidInput("The replied-to message is not in this conversation", "chat.reply_invalid")

class InvalidGroup(reason: String) : DomainException.InvalidInput(reason, "chat.group_invalid")

class InvalidPollVote(reason: String) : DomainException.InvalidInput(reason, "chat.poll_vote_invalid")

class InvalidReaction : DomainException.InvalidInput("Reaction must be 1..32 characters", "chat.reaction_invalid")

class EditWindowPassed : DomainException.RuleViolation("Messages can only be edited for 15 minutes", "chat.edit_window_passed")

class DeleteWindowPassed : DomainException.RuleViolation("Messages can only be deleted for everyone for 2 days", "chat.delete_window_passed")

class PollClosed : DomainException.RuleViolation("The poll is closed", "chat.poll_closed")

class InvalidPollEdit(reason: String) : DomainException.InvalidInput(reason, "chat.poll_invalid")
