package com.debs.utility;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;



public class ResourceLoader {
private final static	Logger logger = LoggerFactory.getLogger(ResourceLoader.class);

	public static InputStream loadFile(String path) throws IOException {
		logger.info("reading resource from location: {}", path);

	    InputStream stream = Thread.currentThread()
	            .getContextClassLoader()
	            .getResourceAsStream(path);

	    if (Objects.nonNull(stream)) {
	        return stream;  // ✅ still open
	    }

	    logger.info("File not found in classpath, trying file system: {}", path);

	    return Files.newInputStream(Path.of(path));
	}

}
