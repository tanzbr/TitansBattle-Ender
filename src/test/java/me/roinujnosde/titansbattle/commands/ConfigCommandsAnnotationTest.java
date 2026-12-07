package me.roinujnosde.titansbattle.commands;

import co.aikar.commands.annotation.Values;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigCommandsAnnotationTest {

    @Test
    void dynamicValuesWhitelistIsNotUsedBeforeLaterArguments() {
        List<String> violations = new ArrayList<>();

        for (Class<?> commandClass : List.of(ConfigCommands.GameCommand.class, ConfigCommands.ArenaCommand.class)) {
            for (Method method : commandClass.getDeclaredMethods()) {
                Parameter[] parameters = method.getParameters();
                for (int i = 0; i < parameters.length - 1; i++) {
                    Parameter parameter = parameters[i];
                    Values values = parameter.getAnnotation(Values.class);
                    if (values == null || !values.value().startsWith("@")) {
                        continue;
                    }

                    violations.add(commandClass.getSimpleName() + "#" + method.getName() + " uses "
                            + values.value() + " before later arguments");
                }
            }
        }

        assertTrue(violations.isEmpty(),
                "Dynamic @Values annotations are runtime whitelists, not just tab completions: " + violations);
    }
}
