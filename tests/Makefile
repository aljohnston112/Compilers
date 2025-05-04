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

run_tester: Tester.class
	java Tester $(word 2,$(ARGS))
Tester.class: Tester.java
	javac Tester.java
