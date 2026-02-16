package org.example.openai.coding.di;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.example.openai.coding.di.Container.Scope.SINGLETON;

public class Container {

    public enum Scope { SINGLETON, PROTOTYPE }

    private final Map<Class<?>, Object> instances = new HashMap<>();
    private final Set<Class<?>> curr = new HashSet<>();
    private final Map<Class<?>, Scope> classScopes = new HashMap<>();

    public void register(Class<?> clazz, Scope scope) {
        classScopes.put(clazz, scope);
    }

    public <T> T getBean(Class<T> clazz) {
        if(classScopes.getOrDefault(clazz, SINGLETON).equals(SINGLETON) &&
                instances.containsKey(clazz)) {
            return clazz.cast(instances.get(clazz));
        }
        return createInstance(clazz);
    }

    private <T> T createInstance(Class<T> clazz) {

        if(!curr.add(clazz)) {
            throw new RuntimeException("Circular Dependency Detected: " + clazz.getName());
        }

        try {
            Constructor<?>[] constructors = clazz.getConstructors();
            Constructor<?> constructor = constructors[0];

            Class<?>[] parameterTypes = constructor.getParameterTypes();
            Object[] dependencies = new Object[parameterTypes.length];

            for (int i = 0; i < parameterTypes.length; i++) {
                dependencies[i] = getBean(parameterTypes[i]);
            }

            T instance = (T) constructor.newInstance(dependencies);
            if (classScopes.getOrDefault(clazz, SINGLETON).equals(SINGLETON)) instances.put(clazz, instance);
            return instance;
        } catch (Exception e) {
            throw new RuntimeException("Failed to create instance: " + clazz.getName(), e);
        } finally {
            curr.remove(clazz);
        }
    }
}
