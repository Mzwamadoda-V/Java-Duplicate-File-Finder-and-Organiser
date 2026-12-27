# Java Duplicate File Finder and Organiser

## 1. Introduction

I developed a Java-based desktop application that allows users to identify, manage and remove duplicate files stored within a selected directory and its subdirectories.

The idea behind this project came from the fact that users often download, copy and store the same files in different locations on their computers without realising it. Over time, these duplicate files occupy unnecessary storage space and make it difficult to manage and locate files.

The application makes use of hashing algorithms to compare file contents and identify duplicate files, even when the files have different names.

Through this project, I was able to apply various programming concepts such as object-oriented programming, recursion, file handling, hashing algorithms, exception handling and graphical user interface development.

## 2. Problem Statement

One of the challenges associated with managing a large number of files is the accumulation of duplicate files across different directories.

Manually identifying duplicate files can be a time-consuming process, particularly when dealing with a large number of files that have different names but contain the same information.

Another challenge is that comparing files based on their names alone does not necessarily guarantee that the files contain the same data.

To address this problem, I developed an application that scans directories and compares files based on their contents, allowing users to identify and remove unnecessary duplicate files while retaining a single copy of each file.

## 3. Project Objectives

The main objective of this project was to develop a Java-based desktop application that simplifies the process of identifying and managing duplicate files stored on a computer.

The specific objectives were to:

- Develop a graphical user interface that allows users to interact with the application.
- Scan a selected directory and its subdirectories.
- Identify and group duplicate files using their sizes and contents.
- Allow users to choose which files to retain.
- Implement an automatic organisation feature that retains a single copy of each file.
- Allow users to monitor the progress of a scan and cancel an ongoing scan.
- Handle errors encountered during file operations.

## 4. System Architecture

I divided the application into five main classes, with each class responsible for performing a specific function within the application.

| Class | Function |
|---|---|
| Main | Starts the application and displays the main window. |
| MainGUI | Handles folder selection, background operations, progress updates and confirmation messages. |
| FileTraverser | Visits folders and groups regular files according to their sizes. |
| HashCalculator | Reads each candidate file and calculates its SHA-256 hash. |
| DuplicateFinder | Groups matching files, prepares the list of files to be moved and verifies their contents. |

## 5. Working Principle

For example, a user may download the same document multiple times, resulting in files with the following names.

- Engineering_Report.pdf
- Engineering_Report (1).pdf
- Engineering_Report (2).pdf

Although these files have different names, their contents may be identical. To determine whether the files are duplicates, I first compare their sizes. If the sizes differ, there is no need to calculate their hash values against one another.

Files that share a size are grouped according to their SHA-256 hash values. The application displays groups containing more than one file. Before moving a selected file, the application compares its contents against the copy that will be retained.

## 6. Hashing Algorithm

The original version made use of MD5 for scanning and included a SHA-1 option in the hash calculator. In the revised version, I made use of SHA-256.

I read each candidate file in portions of up to 65,536 bytes. This allows me to calculate the hash without loading the entire file into memory.

```java
byte[] buffer = new byte[65536];
int count;
while ((count = input.read(buffer)) != -1) {
    FileTraverser.checkCancelled();
    digest.update(buffer, 0, count);
}
```

## 7. Data Structures

I made use of a TreeMap to group file paths according to their sizes. Within each size group, a second TreeMap groups the paths according to their hash values. Each group uses an ArrayList because the number of files is unknown before scanning begins.

For example, if five files have sizes of 10, 10, 11, 11 and 15 bytes, only four files require hashing. The 15-byte file is the only file of its size.

## 8. Multithreading

I implemented a separate scanning thread to allow the user to interact with the application while files are being processed. The application checks for cancellation while visiting folders, processing candidates and reading file contents.

I made use of SwingUtilities.invokeLater to update the interface from the background thread. The progress bar shows the number of candidates processed. File verification and recycling run separately and cannot be cancelled once confirmed.

## 9. Graphical User Interface

I developed the graphical user interface using Java Swing within Apache NetBeans. The interface retains the original Group 34 heading.

![Application start screen with folder selection and scan controls](docs/Start.png)

| Control | Function |
|---|---|
| Browse | Select a folder. |
| Search Files | Scan the folder and its subdirectories. |
| CANCEL | Request cancellation of the scan. |
| Recycle selected | Review the files selected manually. |
| Organise Files | Review the automatic selection, which retains the earliest modified file in each group. |

## 10. Exception Handling

One of the problems I identified during testing was that the original version could group inaccessible files together if they had the same name. The revised version records file access errors separately and excludes failed reads from the matching process.

The application also checks whether the selected directory exists and whether the user has left at least one copy in each group.

## 11. File Verification and Organisation

When selecting files manually, the user decides which copies to keep. When using Organise Files, the application sorts the files according to the date they were last modified. The earliest modified copy is retained. This date does not establish which copy was created first.

Before confirming, the user can review the paths of the files to be moved and the copies that will be retained. The application uses Files.mismatch to compare each pair byte by byte. If the files differ or a path is missing, the operation for that pair is skipped.

The application requests that the operating system move the file to the Recycle Bin. If this feature is unavailable, the application stops the operation without attempting permanent deletion.

## 12. Project Folder Structure

| Path | Description |
|---|---|
| src/duplicatefinder/ | Five Java classes and the NetBeans form |
| test/duplicatefinder/ReviewChecks.java | Automated functional checks |
| docs/ | Application screenshots |
| nbproject/ | NetBeans configuration |
| build.xml | Apache Ant build configuration |
| manifest.mf | Application manifest |

## 13. Installation and Execution

Open the project folder in Apache NetBeans with JDK 23 configured. Select **Clean and Build Project**, then press **F6** to run the application.

Alternatively, with JDK 23 and Apache Ant on your path, run the following commands from the project folder.

```sh
ant jar
java -jar dist/DuplicateFinder.jar
```

To run the automated checks separately after building, use the following commands.

```sh
javac -cp build/classes -d build/classes test/duplicatefinder/ReviewChecks.java
java -cp build/classes duplicatefinder.ReviewChecks
```

I recommend starting with a separate folder containing copies of files. Select Browse, choose the folder and click Search Files. Review each group and the proposed paths before confirming any operation. Scan again to refresh the results.

## 14. Testing and Results

I used temporary files to test the application on Windows using JDK 23. The following results apply to the revised version.

| Functional checks | Passed |
|---|---:|
| Empty folder, SHA-256 reference value and unique file size | 3 |
| Nested duplicate grouping and ordering | 1 |
| Manual choice of retained file and selection of all copies | 2 |
| Changed file, missing candidate and missing retained file | 3 |
| Failed recycling and verified move to a simulated bin | 2 |
| Scan cancellation and a file disappearing during the scan | 2 |
| **Total** | **13** |

### Interface test

The sample folder contained five files. Two documents had copies in a Backup folder and one file had a unique size. The application displayed two duplicate groups and reported zero skipped files.

![Two duplicate groups with the backup copies selected](docs/Results.png)

The screenshot shows the selected files before any removal. The automated checks used a temporary folder to simulate the Recycle Bin. Moving and restoring files through the Windows Recycle Bin still requires a separate test.

## 15. Computational Complexity and Performance Analysis

Comparing every possible pair of 1,000 files would require 1,000 × 999 ÷ 2 = 499,500 comparisons.

Grouping files according to size allows the application to skip files with unique sizes. For n files, d directories and B bytes read during hashing, traversal and grouping take O(d + n log n + B) in the usual model where path and key comparisons have a fixed cost. This includes sorting the duplicate groups. Verification adds the cost of reading the selected files and their retained copies.

The application stores file paths and grouping information in memory. The 64 KiB buffer limits the amount of file content read at a time. I have not measured the processing time on a large drive.

## 16. System Limitations

- Files may change between the final comparison and the move operation. Avoid organising folders while another application is changing their contents.
- A scan may take longer when a large number of files have the same size.
- The application requires operating system support for recycling files.
- The earliest modification date may not correspond to the copy the user prefers.
- Symbolic links are excluded from the scan.

## 17. Future Improvements

- Display the estimated storage space that can be recovered.
- Introduce an activity log for scanning and recycling operations.
- Test the application on larger directories and different file systems.
- Extend the automated tests to cover more graphical interface operations.

## 18. Conclusion

The development of this application allowed me to practically apply the programming concepts I acquired throughout my studies in Computer Engineering.

Through this project, I gained a better understanding of object-oriented programming, recursion, multithreading, file handling, hashing algorithms and the Java Collections Framework.

One of the main challenges I encountered was determining how to efficiently identify duplicate files while ensuring that the graphical user interface remained responsive during the scanning process.

The project also allowed me to understand the importance of selecting appropriate data structures and algorithms when developing software applications that process large amounts of data.

Although there are still improvements that can be made, the application demonstrated its ability to identify and organise duplicate files within the tested directories.

## 19. Improvements Made After Testing

Following the initial development and testing of the application, I identified several areas where the performance, reliability and safety of the application could be improved.

One of the improvements I made was implementing the SHA-256 hashing algorithm and grouping files according to their sizes before calculating their respective hash values. This reduced unnecessary processing, particularly when scanning directories containing files of different sizes.

I also implemented an additional byte-by-byte verification process before removing duplicate files. The purpose of this was to ensure that the contents of the files were still identical before proceeding with the operation.

Furthermore, I replaced permanent file deletion with a Recycle Bin feature to allow users to recover files should they accidentally remove them.

