import java.io.*;
import java.util.*;
import java.util.concurrent.Semaphore;

public class FileSimilarity {

    // Total sum of all files
    static long totalSum = 0;
    static final Semaphore sumMutex = new Semaphore(1);

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: java Sum filepath1 filepath2 filepathN");
            System.exit(1);
        }

        int n = args.length;
        Semaphore admission = new Semaphore(n/2);

        List<List<Long>> fingerPrints = new ArrayList<>(Collections.nCopies(n, (List<Long>) null));

        Thread[] sumThreads = new Thread[n];
        for (int i = 0; i < n; i++) {
            final int idx = i;
            sumThreads[idx] = new Thread(() -> {
                try {
                    admission.acquire();
                    fingerPrints.set(idx, fileSum(args[idx]));
                    admission.release();
                } catch (Exception e) {
                    System.err.println(e);
                }
            });
            sumThreads[i].start();
        }

        for (Thread t : sumThreads) t.join();

        List<Thread> simThreads = new ArrayList<>();

        for (int i = 0; i < args.length; i++) {
            for (int j = i + 1; j < args.length; j++) {
                final int a = i, b = j;
                Thread t = new Thread(() -> {
                    float similarity = similarity(fingerPrints.get(a), fingerPrints.get(b));
                    System.out.println("Similarity between " + args[a] + " and " + args[b] + ": " + (similarity * 100) + "%");
                });
                simThreads.add(t);
                t.start();
            }
        }

        for (Thread t : simThreads) t.join();

        // Printing totalSum
        System.out.println("Total sum: " + totalSum);
    }

    private static List<Long> fileSum(String filePath) throws IOException {
        File file = new File(filePath);
        List<Long> chunks = new ArrayList<>();
        try (FileInputStream inputStream = new FileInputStream(file)) {
            byte[] buffer = new byte[100];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                long sum = sum(buffer, bytesRead);
                chunks.add(sum);
                try {
                    sumMutex.acquire();
                    totalSum += sum;
                    sumMutex.release();
                } catch (InterruptedException ie) {
                    System.err.println(ie);
                }
            }
        }
        return chunks;
    }

    private static long sum(byte[] buffer, int length) {
        long sum = 0;
        for (int i = 0; i < length; i++) {
            sum += Byte.toUnsignedInt(buffer[i]);
        }
        return sum;
    }

    private static float similarity(List<Long> base, List<Long> target) {
        int counter = 0;
        List<Long> targetCopy = new ArrayList<>(target);

        for (Long value : base) {
            if (targetCopy.contains(value)) {
                counter++;
                targetCopy.remove(value);
            }
        }

        return (float) counter / base.size();
    }
}







