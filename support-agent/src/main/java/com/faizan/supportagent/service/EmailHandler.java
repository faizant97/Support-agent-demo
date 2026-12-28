package com.faizan.supportagent.service;

import com.faizan.supportagent.model.IncomingEmail;

@FunctionalInterface
public interface EmailHandler {

    /**
     * Handle a single new email.
     *
     * @return {@code true} if the email was processed successfully and may be
     *         marked as read; {@code false} to leave it unread for a retry on
     *         the next poll.
     */
    boolean handle(IncomingEmail email);
}
