BTM_FILES := $(wildcard *.btm)

generate_java_files: $(wildcard *.btm)
	@for file in $^; do \
  		name="$${file%.btm}"; \
		echo "Processing $$file"; \
		cp $$file $$name.java; \
		echo "Output $$name.java"; \
	done

ARGS := $(filter-out $@,$(MAKECMDGOALS))
BTM_FILE = $(word 2,$(ARGS))
build_and_run:
	cd .. && \
	ant src && \
	cd tests && \
	ant $(BTM_FILE) && \
	java -jar $(basename $(BTM_FILE)).jar

CLASSPATH := "."
run_tester: TestUtil.class Tester.class
	java Tester $(word 2,$(ARGS))
Tester.class: TestUtil.java Tester.java
	javac -cp $(CLASSPATH) Tester.java

iterate: TestUtil.class Tester2.class
	java Tester2 $(word 2,$(ARGS))
Tester2.class: TestUtil.java Tester2.java
	javac -cp $(CLASSPATH) Tester2.java


TestUtil.class: TestUtil.java
	javac -cp $(CLASSPATH) TestUtil.java