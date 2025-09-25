import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;


class Book {
    private final String isbn;
    private String title;
    private String author;
    private final int totalCopies;
    private int availableCopies;

    public Book(String isbn, String title, String author, int copies) {
        if (copies <= 0) throw new IllegalArgumentException("copies must be >= 1");
        this.isbn = Objects.requireNonNull(isbn);
        this.title = Objects.requireNonNull(title);
        this.author = Objects.requireNonNull(author);
        this.totalCopies = copies;
        this.availableCopies = copies;
    }

    public String getIsbn() { return isbn; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public int getTotalCopies() { return totalCopies; }
    public int getAvailableCopies() { return availableCopies; }

    boolean issueOne() {
        if (availableCopies <= 0) return false;
        availableCopies--;
        return true;
    }

    boolean returnOne() {
        if (availableCopies >= totalCopies) return false;
        availableCopies++;
        return true;
    }

    @Override
    public String toString() {
        return String.format("Book[ISBN=%s, Title='%s', Author='%s', Available=%d/%d]",
                isbn, title, author, availableCopies, totalCopies);
    }
}

class User {
    private final String userId;
    private String name;
    private String email;

    public User(String userId, String name, String email) {
        this.userId = Objects.requireNonNull(userId);
        this.name = Objects.requireNonNull(name);
        this.email = Objects.requireNonNull(email);
    }

    public String getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }

    @Override
    public String toString() {
        return String.format("User[id=%s, name='%s', email='%s']", userId, name, email);
    }
}

/** Record representing a loaned book */
class LoanRecord {
    private final String isbn;
    private final String userId;
    private final LocalDate issueDate;
    private final LocalDate dueDate;

    public LoanRecord(String isbn, String userId, LocalDate issueDate, LocalDate dueDate) {
        this.isbn = isbn;
        this.userId = userId;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
    }

    public String getIsbn() { return isbn; }
    public String getUserId() { return userId; }
    public LocalDate getIssueDate() { return issueDate; }
    public LocalDate getDueDate() { return dueDate; }

    @Override
    public String toString() {
        DateTimeFormatter f = DateTimeFormatter.ISO_DATE;
        return String.format("Loan[ISBN=%s, User=%s, Issued=%s, Due=%s]",
                isbn, userId, issueDate.format(f), dueDate.format(f));
    }
}

class Library {
    private final Map<String, Book> catalogByIsbn = new HashMap<>();
    private final Map<String, User> usersById = new HashMap<>();
    // Map userId -> list of loan records
    private final Map<String, List<LoanRecord>> loansByUser = new HashMap<>();
    // Map isbn -> active loan count (optional, can be deduced)
    private final Map<String, Integer> activeLoanCountByIsbn = new HashMap<>();

    // Loan policy: default loan days
    private final int standardLoanDays;

    public Library(int standardLoanDays) {
        if (standardLoanDays <= 0) throw new IllegalArgumentException("standardLoanDays must be > 0");
        this.standardLoanDays = standardLoanDays;
    }

    // Add a book to catalog; if ISBN exists, this implementation rejects duplicates.
    public boolean addBook(Book book) {
        Objects.requireNonNull(book);
        if (catalogByIsbn.containsKey(book.getIsbn())) return false;
        catalogByIsbn.put(book.getIsbn(), book);
        activeLoanCountByIsbn.put(book.getIsbn(), 0);
        return true;
    }

    public boolean registerUser(User user) {
        Objects.requireNonNull(user);
        if (usersById.containsKey(user.getUserId())) return false;
        usersById.put(user.getUserId(), user);
        loansByUser.put(user.getUserId(), new ArrayList<>());
        return true;
    }

    public Optional<Book> searchByIsbn(String isbn) {
        return Optional.ofNullable(catalogByIsbn.get(isbn));
    }

    public List<Book> searchByTitle(String titleQuery) {
        List<Book> res = new ArrayList<>();
        String q = titleQuery.toLowerCase();
        for (Book b : catalogByIsbn.values()) {
            if (b.getTitle().toLowerCase().contains(q)) res.add(b);
        }
        return res;
    }

    public List<Book> searchByAuthor(String authorQuery) {
        List<Book> res = new ArrayList<>();
        String q = authorQuery.toLowerCase();
        for (Book b : catalogByIsbn.values()) {
            if (b.getAuthor().toLowerCase().contains(q)) res.add(b);
        }
        return res;
    }

    /**
     * Issue a book to a user.
     * Returns an Optional containing the LoanRecord if successful, otherwise empty with printed reason.
     */
    public Optional<LoanRecord> issueBook(String userId, String isbn) {
        User user = usersById.get(userId);
        Book book = catalogByIsbn.get(isbn);

        if (user == null) {
            System.out.println("Issue failed: user not found: " + userId);
            return Optional.empty();
        }
        if (book == null) {
            System.out.println("Issue failed: book not found: " + isbn);
            return Optional.empty();
        }
        if (book.getAvailableCopies() <= 0) {
            System.out.println("Issue failed: no copies available for " + isbn);
            return Optional.empty();
        }

        // Optional policy check: limit number of books per user (e.g., 5)
        int maxLoansPerUser = 5;
        List<LoanRecord> userLoans = loansByUser.get(userId);
        if (userLoans.size() >= maxLoansPerUser) {
            System.out.println("Issue failed: user has reached max allowed loans (" + maxLoansPerUser + ")");
            return Optional.empty();
        }

        // Perform the issue
        boolean issued = book.issueOne();
        if (!issued) {
            System.out.println("Issue failed during book.issueOne()");
            return Optional.empty();
        }
        activeLoanCountByIsbn.put(isbn, activeLoanCountByIsbn.getOrDefault(isbn, 0) + 1);
        LocalDate issueDate = LocalDate.now();
        LocalDate dueDate = issueDate.plusDays(standardLoanDays);
        LoanRecord record = new LoanRecord(isbn, userId, issueDate, dueDate);
        userLoans.add(record);
        System.out.println("Issued: " + record);
        return Optional.of(record);
    }

    /**
     * Return a book for a user. Looks for a loan record with matching ISBN.
     * If found, removes the loan record and increases the book's available copies.
     */
    public boolean returnBook(String userId, String isbn) {
        User user = usersById.get(userId);
        Book book = catalogByIsbn.get(isbn);

        if (user == null) {
            System.out.println("Return failed: user not found: " + userId);
            return false;
        }
        if (book == null) {
            System.out.println("Return failed: book not found: " + isbn);
            return false;
        }

        List<LoanRecord> userLoans = loansByUser.get(userId);
        Iterator<LoanRecord> it = userLoans.iterator();
        boolean found = false;
        LoanRecord returnedRecord = null;
        while (it.hasNext()) {
            LoanRecord r = it.next();
            if (r.getIsbn().equals(isbn)) {
                found = true;
                returnedRecord = r;
                it.remove();
                break;
            }
        }

        if (!found) {
            System.out.println("Return failed: this user does not have this book on loan: " + isbn);
            return false;
        }

        boolean returned = book.returnOne();
        if (!returned) {
            System.out.println("Return warning: book.returnOne() failed (copies might exceed total).");
            // still proceed with updating counts conservatively
        }
        activeLoanCountByIsbn.put(isbn, Math.max(0, activeLoanCountByIsbn.getOrDefault(isbn, 1) - 1));
        System.out.println("Returned: " + returnedRecord);
        return true;
    }

    public List<LoanRecord> getLoansForUser(String userId) {
        return Collections.unmodifiableList(loansByUser.getOrDefault(userId, Collections.emptyList()));
    }

    public void printCatalog() {
        System.out.println("Catalog:");
        catalogByIsbn.values().stream()
                .sorted(Comparator.comparing(Book::getTitle))
                .forEach(System.out::println);
    }

    public void printUsers() {
        System.out.println("Registered Users:");
        usersById.values().forEach(System.out::println);
    }

    public void printAllLoans() {
        System.out.println("Active Loans:");
        loansByUser.forEach((userId, loans) -> {
            if (!loans.isEmpty()) {
                System.out.println("User: " + userId);
                loans.forEach(r -> System.out.println("  " + r));
            }
        });
    }
}

public class LibraryManagementSystem {
    public static void main(String[] args) {
        Library library = new Library(14); // 14-day loan period

        // Add books
        library.addBook(new Book("978-0134685991", "Effective Java", "Joshua Bloch", 3));
        library.addBook(new Book("978-0596009205", "Head First Java", "Kathy Sierra", 2));
        library.addBook(new Book("978-0131103627", "The C Programming Language", "Kernighan & Ritchie", 1));

        // Register users
        library.registerUser(new User("u1001", "Alice", "alice@example.com"));
        library.registerUser(new User("u1002", "Bob", "bob@example.com"));

        // Show initial state
        library.printCatalog();
        library.printUsers();

        // Issue books
        library.issueBook("u1001", "978-0134685991");
        library.issueBook("u1001", "978-0596009205");
        library.issueBook("u1002", "978-0134685991");
        library.issueBook("u1002", "978-0131103627");

        // Attempt to issue when unavailable
        library.issueBook("u1002", "978-0131103627");

        // Print loans
        library.printAllLoans();

        // Return a book
        library.returnBook("u1001", "978-0596009205");

        // Search
        System.out.println("Search title 'Java': " + library.searchByTitle("Java"));
        System.out.println("Search author 'Bloch': " + library.searchByAuthor("Bloch"));

        // catalog and loans
        library.printCatalog();
        library.printAllLoans();
    }
}
