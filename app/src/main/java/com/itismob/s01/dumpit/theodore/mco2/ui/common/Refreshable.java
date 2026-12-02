package com.itismob.s01.dumpit.theodore.mco2.ui.common;

/**
 * Implemented by home tab Fragments that can reload their UI when
 * background cloud synchronization updates the local SQLite cache.
 */
public interface Refreshable {
    void refreshData();
}
