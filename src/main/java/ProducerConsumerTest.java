import java.util.concurrent.locks.*;
import java.util.concurrent.*;
import java.util.*;

class CircularBuffer<T> {
    private final Object[] buffer;
    private int head = 0;
    private int tail = 0;
    private int count = 0;
    private final Lock lock = new ReentrantLock();
    private final Condition notEmpty = lock.newCondition();
    private final Condition notFull = lock.newCondition();

    public CircularBuffer(int size) {
        buffer = new Object[size];
    }

    public void put(T item) throws InterruptedException {
        lock.lock();
        try {
            while (count == buffer.length) {
                notFull.await();
            }
            buffer[tail] = item;
            tail = (tail + 1) % buffer.length;
            count++;
            notEmpty.signalAll();
        } finally {
            lock.unlock();
        }
    }

    @SuppressWarnings("unchecked")
    public T take() throws InterruptedException {
        lock.lock();
        try {
            while (count == 0) {
                notEmpty.await();
            }
            T item = (T) buffer[head];
            head = (head + 1) % buffer.length;
            count--;
            notFull.signalAll();
            return item;
        } finally {
            lock.unlock();
        }
    }
}

public class ProducerConsumerTest {
    public static void main(String[] args) throws InterruptedException {
        CircularBuffer<String> buffer1 = new CircularBuffer<>(10);
        CircularBuffer<String> buffer2 = new CircularBuffer<>(10);

        for (int i = 0; i < 5; i++) {
            int threadNo = i + 1;
            Thread producer = new Thread(() -> {
                Random rnd = new Random();
                int counter = 0;
                while (true) {
                    try {
                        String msg = "Потік " + threadNo + " згенерував повідомлення " + counter++;
                        buffer1.put(msg);
                        Thread.sleep(rnd.nextInt(50));
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            });
            producer.setDaemon(true);
            producer.start();
        }

        for (int i = 0; i < 2; i++) {
            int threadNo = i + 1;
            Thread translator = new Thread(() -> {
                while (true) {
                    try {
                        String msg = buffer1.take();
                        String translated = "Потік " + threadNo + " переклав повідомлення: " + msg;
                        buffer2.put(translated);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            });
            translator.setDaemon(true);
            translator.start();
        }

        for (int i = 0; i < 100; i++) {
            String msg = buffer2.take();
            System.out.println(msg);
        }
    }
}
