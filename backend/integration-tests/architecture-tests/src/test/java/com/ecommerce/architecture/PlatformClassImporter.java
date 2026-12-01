package com.ecommerce.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Locates compiled bytecode under {@code backend/services/<module>/target/classes} and
 * {@code backend/shared/<module>/target/classes} so ArchUnit can verify all modules together
 * without pulling all 14 Spring Boot fat-jar classpaths into a single JVM.
 */
final class PlatformClassImporter {

    private PlatformClassImporter() {
    }

    static Path resolveBackendRoot() {
        Path current = Path.of("").toAbsolutePath().normalize();
        while (current != null) {
            if (Files.isDirectory(current.resolve("services"))
                    && Files.isDirectory(current.resolve("shared"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException(
                "Could not locate backend root containing 'services' and 'shared' directories from: "
                        + Path.of("").toAbsolutePath());
    }

    static List<Path> findCompiledModuleDirectories(String parentDirName) {
        Path parent = resolveBackendRoot().resolve(parentDirName);
        if (!Files.isDirectory(parent)) {
            return List.of();
        }
        try (Stream<Path> children = Files.list(parent)) {
            return children
                    .filter(Files::isDirectory)
                    .map(dir -> dir.resolve("target").resolve("classes"))
                    .filter(Files::isDirectory)
                    .sorted()
                    .toList();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to scan compiled modules under " + parent, ex);
        }
    }

    static JavaClasses importPaths(List<Path> directories) {
        if (directories.isEmpty()) {
            return new ClassFileImporter().importClasses();
        }
        return new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPaths(directories);
    }
}
