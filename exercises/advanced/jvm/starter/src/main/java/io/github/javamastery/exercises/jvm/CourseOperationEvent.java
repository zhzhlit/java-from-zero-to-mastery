package io.github.javamastery.exercises.jvm;

import jdk.jfr.Category;
import jdk.jfr.Enabled;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.StackTrace;

@Name(CourseOperationEvent.NAME)
@Label("Course Operation")
@Category({"Java Mastery", "Exercises"})
@Enabled(false)
@StackTrace(false)
public final class CourseOperationEvent extends Event {
    public static final String NAME = "io.github.javamastery.CourseOperation";

    @Label("Operation")
    public String operation;

    @Label("Succeeded")
    public boolean succeeded;
}
