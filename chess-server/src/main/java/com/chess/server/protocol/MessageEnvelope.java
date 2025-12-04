package com.chess.server.protocol;

import com.google.gson.JsonObject;

public class MessageEnvelope {
    private MessageType messageType;
    private int sequenceNumber;
    private JsonObject payloadData;

    public MessageEnvelope(MessageType messageType, int sequenceNumber, JsonObject payloadData) {
        this.messageType = messageType;
        this.sequenceNumber = sequenceNumber;
        this.payloadData = payloadData;
    }

    public MessageType getMessageType() {
        return messageType;
    }

    public void setMessageType(MessageType messageType) {
        this.messageType = messageType;
    }

    public int getSequenceNumber() {
        return sequenceNumber;
    }

    public void setSequenceNumber(int sequenceNumber) {
        this.sequenceNumber = sequenceNumber;
    }

    public JsonObject getPayloadData() {
        return payloadData;
    }

    public void setPayloadData(JsonObject payloadData) {
        this.payloadData = payloadData;
    }
}
