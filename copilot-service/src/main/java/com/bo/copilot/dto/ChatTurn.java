package com.bo.copilot.dto;

/**
 * One earlier message of the chat, sent back by the frontend so the copilot "remembers" the conversation.
 * @param role "user" or "assistant"
 * @param text what was said
 */
public record ChatTurn(String role, String text) {
}
