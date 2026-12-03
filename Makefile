# Makefile Nangor Blast (Java 17)
# Jalankan semua target dari root repository.
 
JAVAC     ?= javac
JAVA      ?= java
JFLAGS    ?= --release 17 -encoding UTF-8
 
SRC_DIR   := src
TEST_DIR  := test
OUT_DIR   := out
CLASSES   := $(OUT_DIR)/classes
TEST_OUT  := $(OUT_DIR)/test-classes
MAIN      := bomberman.Main
 
SOURCES      := $(shell find $(SRC_DIR) -name '*.java')
TEST_SOURCES := $(shell find $(TEST_DIR) -name '*Test.java' 2>/dev/null)
# test/bomberman/model/bomb/BombExplosionTest.java -> bomberman.model.bomb.BombExplosionTest
TEST_CLASSES := $(subst /,.,$(patsubst $(TEST_DIR)/%.java,%,$(TEST_SOURCES)))
 
BUILD_STAMP := $(CLASSES)/.built
TEST_STAMP  := $(TEST_OUT)/.built
 
.PHONY: all build run run-gui test clean help
 
all: build
 
help:
	@echo "Target yang tersedia:"
	@echo "  make build  - kompilasi seluruh kode di $(SRC_DIR)/ ke $(CLASSES)/"
	@echo "  make run    - build lalu menjalankan game ($(MAIN))"
	@echo "  make test   - build lalu menjalankan semua *Test di $(TEST_DIR)/"
	@echo "  make clean  - menghapus folder $(OUT_DIR)/"
 
build: $(BUILD_STAMP)
 
# Kompilasi ulang hanya jika ada file sumber yang berubah.
$(BUILD_STAMP): $(SOURCES)
	@rm -rf $(CLASSES)
	@mkdir -p $(CLASSES)
	$(JAVAC) $(JFLAGS) -d $(CLASSES) $(SOURCES)
	@touch $@
 
# Game membaca config/red-mountain.txt dengan path relatif, jadi dijalankan dari root repo.
run: build
	$(JAVA) -cp $(CLASSES) $(MAIN)
run-gui: build
	$(JAVA) -cp $(CLASSES) bomberman.gui.GuiMain
 
$(TEST_STAMP): $(BUILD_STAMP) $(TEST_SOURCES)
	@rm -rf $(TEST_OUT)
	@mkdir -p $(TEST_OUT)
	$(JAVAC) $(JFLAGS) -cp $(CLASSES) -d $(TEST_OUT) $(TEST_SOURCES)
	@touch $@
 
# Setiap class test memiliki main() dan melempar AssertionError jika gagal,
# sehingga make berhenti dengan status gagal pada test pertama yang gagal.
test: $(TEST_STAMP)
	@set -e; for t in $(TEST_CLASSES); do \
		echo "== $$t"; \
		$(JAVA) -cp $(CLASSES):$(TEST_OUT) $$t; \
	done
 
clean:
	rm -rf $(OUT_DIR)
 