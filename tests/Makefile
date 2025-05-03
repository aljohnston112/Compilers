BTM_FILES := $(wildcard *.btm)

all: $(wildcard *.btm)
	@for file in $^; do \
  		name="$${file%.btm}"; \
		echo "Processing $$file"; \
		cp $$file $$name.java; \
		echo "Output $$name.java"; \
	done