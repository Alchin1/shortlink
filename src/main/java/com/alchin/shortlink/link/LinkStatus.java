package com.alchin.shortlink.link;

import com.fasterxml.jackson.annotation.JsonValue;

import java.util.Locale;

public enum LinkStatus {
    ACTIVE, EXPIRED, DISABLED;

    @JsonValue
    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }
}
