package com.peerup.data;

import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.*;

/** Shared FXML app records and persistent data structures. */
public final class PeerUpData {
    public record Account(String email,String passwordHash,String role) implements Serializable {}
    public record Tutor(String name,String year,String program,String subjects,String availability,double rating,int ratingCount) implements Serializable {
        @Override public String toString(){return name+" • "+year+" • "+program+" • "+subjects+" • ★ "+String.format(Locale.US,"%.1f",rating)+" • "+availability;}
    }
    public record Request(String student,String tutor,String subject,String date,String time,String note,String state,LocalDateTime created) implements Serializable {
        @Override public String toString(){return student+" requested "+subject+" with "+tutor+" • "+date+" "+time+" • "+state;}
    }
    public record Session(String student,String tutor,String subject,String date,String time,String state) implements Serializable {
        @Override public String toString(){return state+" • "+subject+" • "+tutor+" • "+date+" "+time;}
    }
    public record Message(String from,String to,String body,LocalDateTime at) implements Serializable {
        @Override public String toString(){return "["+at.toLocalTime()+"] "+from+": "+body;}
    }
    public record Notice(LocalDateTime at,String text) implements Comparable<Notice>,Serializable {
        public int compareTo(Notice other){return at.compareTo(other.at);}
        @Override public String toString(){return at+" • "+text;}
    }
    public static final Map<String,Account> accounts=new HashMap<>();
    public static final List<Tutor> tutors=new ArrayList<>(),searchResults=new ArrayList<>();
    public static final Queue<Request> requests=new ArrayDeque<>();
    public static final List<Session> sessions=new ArrayList<>();
    public static final LinkedList<Message> messages=new LinkedList<>();
    public static final LinkedList<String> history=new LinkedList<>();
    public static final PriorityQueue<Notice> notices=new PriorityQueue<>();
    private static final Path FILE=Path.of(System.getProperty("user.home"),".peerup","fxml-data.bin");
    static {if(!load())seed();}
    private static void seed(){accounts.put("student@unor.edu.ph",new Account("student@unor.edu.ph",hash("student123"),"Student / Tutee"));accounts.put("mika@unor.edu.ph",new Account("mika@unor.edu.ph",hash("tutor123"),"Peer Tutor"));tutors.addAll(List.of(new Tutor("Mika Santos","3rd Year","BSIT","Programming, Java","Mon/Wed 2–5 PM",4.9,10),new Tutor("Paolo Reyes","4th Year","BSCS","Data Structures, Algorithms","Tue/Thu 10 AM–1 PM",4.7,8),new Tutor("Trisha Cruz","3rd Year","BSIS","Database Systems, SQL","Friday 1–4 PM",4.8,6),new Tutor("Jared Lim","2nd Year","BSIT","Programming, C++","Weekends",4.5,4)));sessions.add(new Session("student","Mika Santos","Java Programming","Sep 12, 2025","10:00 AM","Confirmed"));history.add("Seeded PeerUp demo data");}
    private static boolean load(){if(!Files.exists(FILE))return false;try(ObjectInputStream in=new ObjectInputStream(Files.newInputStream(FILE))){Snapshot s=(Snapshot)in.readObject();accounts.putAll(s.accounts);tutors.addAll(s.tutors);requests.addAll(s.requests);sessions.addAll(s.sessions);messages.addAll(s.messages);history.addAll(s.history);notices.addAll(s.notices);return !accounts.isEmpty();}catch(Exception e){return false;}}
    public static String hash(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
    public static synchronized void save(){try{Files.createDirectories(FILE.getParent());try(ObjectOutputStream out=new ObjectOutputStream(Files.newOutputStream(FILE))){out.writeObject(new Snapshot(new HashMap<>(accounts),new ArrayList<>(tutors),new ArrayDeque<>(requests),new ArrayList<>(sessions),new LinkedList<>(messages),new LinkedList<>(history),new PriorityQueue<>(notices)));}}catch(IOException e){System.err.println("PeerUp save failed: "+e.getMessage());}}
    private record Snapshot(Map<String,Account> accounts,List<Tutor> tutors,Queue<Request> requests,List<Session> sessions,LinkedList<Message> messages,LinkedList<String> history,PriorityQueue<Notice> notices) implements Serializable{}
    private PeerUpData(){}
}
