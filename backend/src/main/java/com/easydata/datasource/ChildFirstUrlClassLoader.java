package com.easydata.datasource;

import java.net.URL;
import java.net.URLClassLoader;

/**
 * 业务库 JDBC 驱动子优先隔离类加载器（禁止污染主应用全局 ClassPath，支持同 JVM 多版本驱动共存）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class ChildFirstUrlClassLoader extends URLClassLoader {

    private static final String[] PARENT_FIRST_PREFIXES = {
            "java.",
            "javax.",
            "jakarta.",
            "jdk.",
            "sun.",
            "org.slf4j.",
            "org.w3c.",
            "org.xml."
    };

    public ChildFirstUrlClassLoader(URL[] urls, ClassLoader parent) {
        super(urls, parent);
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        synchronized (getClassLoadingLock(name)) {
            Class<?> loaded = findLoadedClass(name);
            if (loaded != null) {
                return loaded;
            }
            if (isParentFirst(name)) {
                return super.loadClass(name, resolve);
            }
            try {
                Class<?> found = findClass(name);
                if (resolve) {
                    resolveClass(found);
                }
                return found;
            } catch (ClassNotFoundException ignored) {
                return super.loadClass(name, resolve);
            }
        }
    }

    private boolean isParentFirst(String className) {
        for (String prefix : PARENT_FIRST_PREFIXES) {
            if (className.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
