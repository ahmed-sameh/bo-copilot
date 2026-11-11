package com.bo.common.messaging;

/** RabbitMQ names shared by every service. Add routing keys here as events are introduced. */
public final class Events {
    public static final String EXCHANGE = "bo.events";

    // routing keys (examples - publishers/consumers come later)
    public static final String REQUEST_SUBMITTED = "request.submitted";
    public static final String REQUEST_APPROVED = "request.approved";
    public static final String REQUEST_REJECTED = "request.rejected";
    public static final String REQUEST_EXECUTED = "request.executed";
    public static final String AI_CALL_COMPLETED = "copilot.ai-call.completed";
    public static final String PING = "system.ping";

    private Events() {}
}
