public class Patient {
    final String id;
    final String name;
    int severity;
    final long sequence;

    Patient(String id, String name, int severity, long sequence) {
        this.id = id;
        this.name = name;
        this.severity = severity;
        this.sequence = sequence;
    }

    boolean isBefore(Patient other) {
        if (severity != other.severity) return severity < other.severity;
        return sequence < other.sequence;
    }
}
