# Starter validation

- Validated locally using installed JDK 21, targeting Java 17.
- Compiled 58 Java source files (main and standalone tests).
- Optional JUnit adapter was not compiled: its local JUnit jar is not bundled.
- Offline baseline: 9 PASS, 0 FAIL.
- Full starter acceptance suite: 9 PASS, 23 FAIL, exit 1, as intended because implementation targets remain unimplemented.
- Java source files including JUnit adapter: 59.
- Java nonblank lines (including comments and tests): 2117.

The full five-million-event matrix, corrected histogram, safe publication,
protocol recovery and model checking are implementation targets; no performance
or correctness claims are made for unfinished classes.