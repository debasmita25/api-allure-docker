package com.debs.utility;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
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
	    	logger.info("read resource from classpath location: {}", path);
	        return stream;  // ✅ still open
	    }

	    logger.info("File not found in classpath, trying file system: {}", path);
 
	    return Files.newInputStream(Path.of(path));
	}
	
	// 🔥 NEW METHOD (for multipart / path resolution)
    public static File resolveFile(String path) {

        logger.info("Resolving file: {}", path);

        // 1. Direct file system
        File file = new File(path);
        if (file.exists()) {
            logger.info("File found in file system: {}", path);
            return file;
        }

        // 2. Classpath → convert to File
        try {
            URL resource = Thread.currentThread()
                    .getContextClassLoader()
                    .getResource(path);

            if (resource != null) {
                File cpFile = new File(resource.toURI());
                logger.info("File found in classpath: {}", path);
                return cpFile;
            }
        } catch (Exception e) {
            logger.error("Error resolving classpath resource: {}", path, e);
        }

        // 3. Fallback (common in test frameworks)
        File fallback = new File("src/test/resources/" + path);
        if (fallback.exists()) {
            logger.info("File found in fallback location: {}", fallback.getPath());
            return fallback;
        }

        logger.error("File not found anywhere: {}", path);
        return null;
    }

}
