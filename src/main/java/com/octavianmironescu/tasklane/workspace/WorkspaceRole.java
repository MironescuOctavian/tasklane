package com.octavianmironescu.tasklane.workspace;

/**
 * Roles from least to most powerful. Declaration order matters: {@link #atLeast} compares ordinals.
 * <ul>
 *   <li>VIEWER: read boards and receive live updates</li>
 *   <li>MEMBER: create, edit, move and delete cards</li>
 *   <li>ADMIN: create boards and columns, add members</li>
 *   <li>OWNER: everything, including granting OWNER</li>
 * </ul>
 */
public enum WorkspaceRole {
    VIEWER,
    MEMBER,
    ADMIN,
    OWNER;

    public boolean atLeast(WorkspaceRole required) {
        return ordinal() >= required.ordinal();
    }
}
