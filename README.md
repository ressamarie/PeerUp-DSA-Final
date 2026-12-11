# PeerUp
PeerUp is a JavaFX peer-tutoring platform for UNO-R College of Information Technology students. Tutees can find a tutor, send a tutoring request, schedule a session, exchange messages, receive reminders, rate tutors and review their tutoring history. Peer tutors can manage their profile and accept requests.
The project was built for Data Structures and Algorithms. Its main focus is the Queue (FIFO) that manages tutoring requests, supported by several other data structures.
# Features
1. User authentication (login and registration)
2. Tutor profile management
3. Tutor search
4. Tutor result sorting
5. Tutoring request management
6. Session scheduling
7. Messaging
8. Notifications and reminders
9. Rating and feedback
10. Tutoring history
11. Navigation includes Back and Undo buttons.

# Data Structures and Algorithms
| Feature	                |                                  Data structure / Algorithm                                  |                             Where |
|:------------------------|:--------------------------------------------------------------------------------------------:|----------------------------------:|
| Tutoring requests       |         Queue (FIFO) using `ArrayDeque`: enqueue, dequeue, peek in O(1); no skipping         |             `PeerUpData.requests` |
| Account lookup by email                        |                                               Hand-written hash table with separate chaining and rehashing                                               |                                  		`structures/ChainedHashTable.java`|
| Tutor search |Hand-written linear search, O(n)|		`structures/TutorAlgorithms.linearSearch`
|Result sorting (rating, name, availability)|Hand-written bubble sort with early exit|		`structures/TutorAlgorithms.bubbleSort`|
|Tutors, search results, sessions|`ArrayList`|		`PeerUpData`|
|Messages and tutoring history|`LinkedList`|`PeerUpData.messages`, `PeerUpData.history`
|Back navigation and Undo|Stacks (`ArrayDeque` push/pop)|		`MainController`
|Notifications and reminders	|`PriorityQueue` (earliest first)|`PeerUpData.notices`



	
# Requirements
JDK 17 or newer
Apache Maven 3.8 or newer
Internet access the first time, so Maven can download JavaFX 21 (declared in `pom.xml`)
# How to run
```bash
git clone <this repository's URL>
cd <repository folder>
mvn clean javafx:run
```
In IntelliJ IDEA: open the folder as a Maven project, wait for the dependencies to load, then run `com.peerup.PeerUpApp` (or use the Maven goal `javafx:run`).
# Demo accounts
| ROLE       |     EMAIL      |      PASSWORD |
|:-----------|:--------------:|--------------:|
| Student / Tutee	           | `student@unor.edu.ph`| `student123` |
|Peer Tutor|   `mika@unor.edu.ph`  |   `tutor123`|
	
		
You can also register a new account (email must end in `@unor.edu.ph`, password at least 6 characters). These are demo credentials only; passwords are stored as SHA-256 hashes.
Data storage
App data is saved to `~/.peerup/fxml-data.bin` in your user folder. Delete that file to reset the app to its demo data.
# Project structure
```
pom.xml
src/main/java/com/peerup/
  PeerUpApp.java            application entry point
  controller/               JavaFX controllers (MainController handles navigation, Back and Undo)
  data/PeerUpData.java      records and shared data structures, save and load
  structures/               ChainedHashTable, TutorAlgorithms (linear search, bubble sort)
src/main/resources/com/peerup/view/
  *.fxml, peerup.css        screens and styling
  avatars/, navigation buttons/, peerup-logo.png
```