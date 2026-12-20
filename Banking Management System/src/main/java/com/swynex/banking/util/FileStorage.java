package com.swynex.banking.util;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Handles persistent local file storage using Java object serialization
 * with atomic temporary-file replacement and backup recovery.
 */
public class FileStorage {
    public static final String DEFAULT_DATA_FILE = "data/swynex_bank_data.dat";

    private final Path dataFilePath;
    private final Path backupFilePath;

    public FileStorage() {
        this(Paths.get(DEFAULT_DATA_FILE));
    }

    public FileStorage(Path dataFilePath) {
        this.dataFilePath = dataFilePath.toAbsolutePath();
        this.backupFilePath = Paths.get(this.dataFilePath + ".bak");
    }

    /**
     * Loads persisted bank data if available. Falls back to backup if the main file
     * is corrupted, or starts with an empty snapshot if no valid file exists.
     */
    public BankDataSnapshot load() {
        if (Files.exists(dataFilePath)) {
            try {
                return readSnapshot(dataFilePath);
            } catch (IOException | ClassNotFoundException | ClassCastException ex) {
                System.err.println("[WARNING] Primary data file could not be read (" + ex.getMessage() + ").");
                quarantineCorruptedFile(dataFilePath);
            }
        }

        if (Files.exists(backupFilePath)) {
            try {
                BankDataSnapshot recovered = readSnapshot(backupFilePath);
                System.err.println("[INFO] Successfully recovered banking records from backup file.");
                save(recovered);
                return recovered;
            } catch (IOException | ClassNotFoundException | ClassCastException ex) {
                System.err.println("[WARNING] Backup data file is also unreadable. Starting with fresh storage.");
            }
        }

        return new BankDataSnapshot();
    }

    /**
     * Saves the snapshot atomically via a temporary file so valid data is never overwritten
     * with incomplete records.
     */
    public synchronized void save(BankDataSnapshot snapshot) throws IOException {
        if (snapshot == null) {
            throw new IllegalArgumentException("Snapshot must not be null.");
        }

        Path parentDir = dataFilePath.getParent();
        if (parentDir != null) {
            Files.createDirectories(parentDir);
        }

        Path tempFile = Paths.get(dataFilePath + ".tmp");
        try (ObjectOutputStream out = new ObjectOutputStream(
                new BufferedOutputStream(Files.newOutputStream(tempFile)))) {
            out.writeObject(snapshot);
            out.flush();
        } catch (IOException ex) {
            Files.deleteIfExists(tempFile);
            throw ex;
        }

        if (Files.exists(dataFilePath)) {
            Files.copy(dataFilePath, backupFilePath, StandardCopyOption.REPLACE_EXISTING);
        }

        try {
            Files.move(tempFile, dataFilePath,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(tempFile, dataFilePath, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private BankDataSnapshot readSnapshot(Path path)
            throws IOException, ClassNotFoundException {
        if (Files.size(path) == 0) {
            throw new IOException("Data file is empty");
        }
        try (ObjectInputStream in = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(path)))) {
            Object obj = in.readObject();
            if (!(obj instanceof BankDataSnapshot)) {
                throw new ClassCastException("Unexpected data format in storage file.");
            }
            BankDataSnapshot snapshot = (BankDataSnapshot) obj;
            if (snapshot.getCustomers() == null || snapshot.getAccounts() == null
                    || snapshot.getEmailToCustomerId() == null || snapshot.getAllTransactions() == null) {
                throw new IOException("Incomplete data snapshot detected.");
            }
            return snapshot;
        }
    }

    private void quarantineCorruptedFile(Path path) {
        try {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            Path quarantinePath = Paths.get(path + ".corrupted." + timestamp);
            Files.move(path, quarantinePath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
            // Best-effort quarantine so valid backups or fresh state can continue.
        }
    }

    public Path getDataFilePath() {
        return dataFilePath;
    }
}
