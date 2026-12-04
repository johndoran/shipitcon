package com.shipitcon.entity;

import com.shipitcon.team.Organiser;

/** Something one person on the Team is on: picked from a dropdown, and they're told in their inbox. */
public interface Owned {

    Organiser getOwner();

    void setOwner(Organiser owner);
}
