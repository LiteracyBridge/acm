package org.literacybridge.acm.gui.fx.dashboard;

import java.util.Collections;
import java.util.List;

// One row of the Validation list: a section (Errors, Warnings), a category
// inside it (Playlists, Content, Languages), or a single issue message.
public class ValidationRow {
    public enum Kind { SECTION, CATEGORY, ISSUE }

    private final Kind kind;
    private final String name;
    private final List<ValidationRow> children;

    private ValidationRow(Kind kind, String name, List<ValidationRow> children) {
        this.kind = kind;
        this.name = name;
        this.children = children;
    }

    public static ValidationRow section(String name, List<ValidationRow> categories) {
        return new ValidationRow(Kind.SECTION, name, categories);
    }

    public static ValidationRow category(String name, List<ValidationRow> issues) {
        return new ValidationRow(Kind.CATEGORY, name, issues);
    }

    public static ValidationRow issue(String message) {
        return new ValidationRow(Kind.ISSUE, message, Collections.emptyList());
    }

    public Kind getKind() {
        return kind;
    }

    public String getName() {
        return name;
    }

    public List<ValidationRow> getChildren() {
        return Collections.unmodifiableList(children);
    }

    // How many issue messages are in this row and everything under it.
    public int getIssueCount() {
        if (kind == Kind.ISSUE) {
            return 1;
        }
        int count = 0;
        for (ValidationRow child : children) {
            count += child.getIssueCount();
        }
        return count;
    }
}
