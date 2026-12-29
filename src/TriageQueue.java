import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class TriageQueue {
    private final ArrayList<Patient> heap = new ArrayList<>();
    private final HashMap<String, Integer> indexOf = new HashMap<>();
    private long nextSequence = 1;

    public void admit(String id, String name, int severity) {
        if (id.isEmpty() || name.isEmpty()) throw new IllegalArgumentException("ID and name are required.");
        checkSeverity(severity);
        if (indexOf.containsKey(id)) throw new IllegalArgumentException("Patient ID " + id + " already exists.");
        heap.add(new Patient(id, name, severity, nextSequence++));
        indexOf.put(id, heap.size() - 1);
        siftUp(heap.size() - 1);
    }

    public Patient serveNext() {
        if (heap.isEmpty()) throw new IllegalArgumentException("The queue is empty.");
        return removeAt(0);
    }

    public void updateSeverity(String id, int severity) {
        checkSeverity(severity);
        int i = find(id);
        heap.get(i).severity = severity;
        siftUp(i);
        siftDown(indexOf.get(id));
    }

    public Patient remove(String id) {
        return removeAt(find(id));
    }

    public int find(String id) {
        Integer i = indexOf.get(id);
        if (i == null) throw new IllegalArgumentException("No patient found with ID " + id + ".");
        return i;
    }

    public List<Patient> getAll() { return new ArrayList<>(heap); }

    public int size() { return heap.size(); }

    public boolean isValid() {
        if (indexOf.size() != heap.size()) return false;
        for (int i = 0; i < heap.size(); i++) {
            Integer stored = indexOf.get(heap.get(i).id);
            if (stored == null || stored != i) return false;
            if (i > 0 && heap.get(i).isBefore(heap.get((i - 1) / 2))) return false;
        }
        return true;
    }

    private void checkSeverity(int severity) {
        if (severity < 1 || severity > 5) throw new IllegalArgumentException("Severity must be from 1 to 5.");
    }

    private Patient removeAt(int i) {
        int last = heap.size() - 1;
        swap(i, last);
        Patient removed = heap.remove(last);
        indexOf.remove(removed.id);
        if (i < heap.size()) {
            siftUp(i);
            siftDown(i);
        }
        return removed;
    }

    private void swap(int i, int j) {
        Patient a = heap.get(i);
        Patient b = heap.get(j);
        heap.set(i, b);
        heap.set(j, a);
        indexOf.put(b.id, i);
        indexOf.put(a.id, j);
    }

    private void siftUp(int i) {
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (!heap.get(i).isBefore(heap.get(parent))) break;
            swap(i, parent);
            i = parent;
        }
    }

    private void siftDown(int i) {
        while (true) {
            int left = 2 * i + 1, right = left + 1, best = i;
            if (left < heap.size() && heap.get(left).isBefore(heap.get(best))) best = left;
            if (right < heap.size() && heap.get(right).isBefore(heap.get(best))) best = right;
            if (best == i) return;
            swap(i, best);
            i = best;
        }
    }
}
