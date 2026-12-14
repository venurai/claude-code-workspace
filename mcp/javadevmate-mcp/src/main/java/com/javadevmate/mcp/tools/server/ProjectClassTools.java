package com.javadevmate.mcp.tools.server;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.classreading.CachingMetadataReaderFactory;
import org.springframework.core.type.classreading.MetadataReader;
import org.springframework.core.type.classreading.MetadataReaderFactory;
import org.springframework.core.type.ClassMetadata;
import org.springframework.stereotype.Component;

/**
 * Lists the project's classes with their kind, annotations, parent types and source path.
 *
 * <p>Security: this tool reads only class structure from compiled bytecode (names, modifiers,
 * annotation and type names). It never reads field values, method bodies, application
 * configuration, or environment variables, so passwords and secrets cannot appear in its output.
 * Source files are only checked for existence, never read.
 */
@Component
public class ProjectClassTools {

	private static final String BASE_PACKAGE = "com.javadevmate.mcp";
	private static final String MAIN_SOURCE_ROOT = "src/main/java";
	private static final String TEST_SOURCE_ROOT = "src/test/java";

	private final PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
	private final MetadataReaderFactory readerFactory = new CachingMetadataReaderFactory();

	@McpTool(name = "list_project_classes",
			description = "List the classes of the javadevmate-mcp project: fully qualified name, kind (class, interface, record, enum, annotation), annotations, parent class, interfaces, and the source file path. Only structure is returned, never field values or secrets.")
	public List<ProjectClassInfo> listProjectClasses(
			@McpToolParam(description = "Optional package prefix to filter by, for example com.javadevmate.mcp.service. Must start with com.javadevmate.mcp. Omit to list all classes.", required = false)
			String packagePrefix) {
		String filter = (packagePrefix == null || packagePrefix.isBlank()) ? BASE_PACKAGE : packagePrefix.trim();
		if (!filter.startsWith(BASE_PACKAGE)) {
			throw new IllegalArgumentException("packagePrefix must start with " + BASE_PACKAGE);
		}

		List<ProjectClassInfo> classes = new ArrayList<>();
		try {
			Resource[] resources = resolver.getResources(
					"classpath*:" + BASE_PACKAGE.replace('.', '/') + "/**/*.class");
			for (Resource resource : resources) {
				MetadataReader reader = readerFactory.getMetadataReader(resource);
				ClassMetadata meta = reader.getClassMetadata();
				if (!meta.getClassName().startsWith(filter)) {
					continue;
				}
				classes.add(toInfo(reader));
			}
		} catch (IOException ex) {
			throw new UncheckedIOException("Could not scan project classes", ex);
		}

		classes.sort(Comparator.comparing(ProjectClassInfo::className));
		return classes;
	}

	private ProjectClassInfo toInfo(MetadataReader reader) {
		ClassMetadata meta = reader.getClassMetadata();
		String className = meta.getClassName();
		String superClass = meta.getSuperClassName();
		Set<String> annotations = reader.getAnnotationMetadata().getAnnotationTypes();

		return new ProjectClassInfo(
				className,
				kindOf(meta, superClass),
				sourcePathOf(className),
				superClass,
				List.of(meta.getInterfaceNames()),
				annotations.stream().map(ProjectClassTools::simpleName).sorted().toList());
	}

	private static String kindOf(ClassMetadata meta, String superClass) {
		if (meta.isAnnotation()) {
			return "annotation";
		}
		if (meta.isInterface()) {
			return "interface";
		}
		if ("java.lang.Record".equals(superClass)) {
			return "record";
		}
		if ("java.lang.Enum".equals(superClass)) {
			return "enum";
		}
		return "class";
	}

	/** Maps a class name to its .java file under src/main/java or src/test/java, if it exists. */
	private static String sourcePathOf(String className) {
		// Inner classes (Outer$Inner) live in the file of their outer class.
		String outer = className.split("\\$")[0];
		String relative = outer.replace('.', '/') + ".java";
		for (String root : List.of(MAIN_SOURCE_ROOT, TEST_SOURCE_ROOT)) {
			Path candidate = Path.of(root, relative);
			if (Files.isRegularFile(candidate)) {
				return candidate.toString().replace('\\', '/');
			}
		}
		return "not found in source (compiled only)";
	}

	private static String simpleName(String fullName) {
		int dot = fullName.lastIndexOf('.');
		return dot >= 0 ? fullName.substring(dot + 1) : fullName;
	}

	/** One class's structure. No field values, no method bodies, no configuration. */
	public record ProjectClassInfo(
			String className,
			String kind,
			String sourcePath,
			String superClass,
			List<String> interfaces,
			List<String> annotations) {
	}
}
