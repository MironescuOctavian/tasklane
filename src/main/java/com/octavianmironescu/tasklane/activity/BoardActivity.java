package com.octavianmironescu.tasklane.activity;

/** Spring application event, published when a board changes. Broadcast after the transaction commits. */
public record BoardActivity(ActivityResponse activity) {
}
