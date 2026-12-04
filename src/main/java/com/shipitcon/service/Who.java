package com.shipitcon.service;

import com.shipitcon.entity.Owned;

import java.util.Collection;
import java.util.List;

/** "Just mine": the things one person on the Team is on, by username (any case). Blank keeps everything. Pure. */
public final class Who {

    private Who() {
    }

    public static <T extends Owned> List<T> keep(Collection<T> items, String username) {
        if (username == null || username.isBlank()) {
            return List.copyOf(items);
        }
        return items.stream()
                .filter(i -> i.getOwner() != null && i.getOwner().getUsername() != null
                        && i.getOwner().getUsername().equalsIgnoreCase(username.trim()))
                .toList();
    }
}
