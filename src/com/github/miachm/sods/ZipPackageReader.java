package com.github.miachm.sods;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reads all entries from an ODF ZIP package into memory.
 */
class ZipPackageReader {

    static Map<String, byte[]> readAll(InputStream in) throws IOException {
        return readAll(new Uncompressor(in), Long.MAX_VALUE);
    }

    /** Closes the package. Fails if its entries take more than maxSize bytes together. */
    static Map<String, byte[]> readAll(Uncompressor uncompressor, long maxSize) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        try {
            long left = maxSize;
            String name;
            while ((name = uncompressor.nextFile()) != null) {
                byte[] data = readStream(uncompressor.getInputStream(), left);
                left -= data.length;
                entries.put(name, data);
            }
        } finally {
            uncompressor.close();
        }
        return entries;
    }

    private static byte[] readStream(InputStream in, long maxSize) throws IOException {
        if (in == null) {
            return new byte[0];
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = in.read(buffer)) >= 0) {
            if (read > maxSize - output.size()) {
                throw new IOException("The uncompressed contents are larger than the limit in the load options");
            }
            output.write(buffer, 0, read);
        }
        return output.toByteArray();
    }
}
