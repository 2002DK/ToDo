# To Do

A small desktop To Do list app written in Java (Swing), with no external dependencies.

## Features

- Add tasks
- Click a task's checkbox (or select it and click "Toggle Complete") to mark it done
- Select a task and press Delete or click "Delete Selected" to remove it
- Tasks are saved to `tasks.json` automatically on every change and when the window is closed, and reloaded on the next run

## Requirements

A JDK (11+) is required to compile and run the app. No build tool or external libraries are needed.

## Build and run

From the project root:

```bash
javac -d out src/*.java
java -cp out TodoApp
```

`tasks.json` will be created in the directory you run the app from.

## Project structure

```
src/
  Task.java          - task model (text + done flag)
  TaskStorage.java    - hand-rolled JSON read/write for tasks.json
  TodoApp.java        - Swing GUI and entry point (main)
```
