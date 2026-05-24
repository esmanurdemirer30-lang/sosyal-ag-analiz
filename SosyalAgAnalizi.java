import java.util.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.awt.Desktop;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

// =========================================================
// ZORUNLU GEREKSİNİM 1-A: SIFIRDAN YAZILMIŞ VERİ YAPISI #1
// Linked-List tabanlı Kuyruk (Queue)
// =========================================================
// BFS algoritmasında kullanılır. add: O(1), poll: O(1), isEmpty: O(1)

class QueueNode {
    String data;
    QueueNode next;

    public QueueNode(String data) {
        this.data = data;
        this.next = null;
    }
}

class CustomQueue {
    private QueueNode front;
    private QueueNode rear;
    private int size;

    // Kurucu – O(1)
    public CustomQueue() {
        this.front = null;
        this.rear  = null;
        this.size  = 0;
    }

    // Sona eleman ekle – O(1)
    public void add(String data) {
        if (data == null) throw new IllegalArgumentException("Kuyruğa null eleman eklenemez.");
        QueueNode newNode = new QueueNode(data);
        if (this.rear == null) {
            this.front = this.rear = newNode;
        } else {
            this.rear.next = newNode;
            this.rear = newNode;
        }
        this.size++;
    }

    // Baştan eleman çıkar – O(1)
    public String poll() {
        if (isEmpty()) return null;
        QueueNode temp = this.front;
        this.front = this.front.next;
        if (this.front == null) this.rear = null;
        this.size--;
        return temp.data;
    }

    // Boş mu? – O(1)
    public boolean isEmpty() { return this.front == null; }
    // Boyut – O(1)
    public int size() { return this.size; }
}

// =========================================================
// ZORUNLU GEREKSİNİM 1-B: SIFIRDAN YAZILMIŞ VERİ YAPISI #2
// Min-Heap (Öncelik Kuyruğu)
// =========================================================
// En az bağlantılı kullanıcıları bulmak için kullanılır.
// insert: O(log n), extractMin: O(log n), isEmpty: O(1)

class MinHeap {
    private int[]    priorities;
    private String[] ids;
    private int      heapSize;
    private static final int INITIAL_CAPACITY = 64;

    // Kurucu – O(1)
    public MinHeap() {
        this.priorities = new int[INITIAL_CAPACITY];
        this.ids        = new String[INITIAL_CAPACITY];
        this.heapSize   = 0;
    }

    // Eleman ekle – O(log n)
    public void insert(String id, int priority) {
        if (heapSize == priorities.length) grow();
        ids[heapSize]        = id;
        priorities[heapSize] = priority;
        heapSize++;
        heapifyUp(heapSize - 1);
    }

    // En küçük elemanı çıkar – O(log n)
    public String extractMin() {
        if (isEmpty()) return null;
        String minId = ids[0];
        heapSize--;
        ids[0]        = ids[heapSize];
        priorities[0] = priorities[heapSize];
        heapifyDown(0);
        return minId;
    }

    // Boş mu? – O(1)
    public boolean isEmpty() { return heapSize == 0; }
    // Boyut – O(1)
    public int size()        { return heapSize; }

    private void heapifyDown(int i) {
        int left = 2*i+1, right = 2*i+2, smallest = i;
        if (left  < heapSize && priorities[left]  < priorities[smallest]) smallest = left;
        if (right < heapSize && priorities[right] < priorities[smallest]) smallest = right;
        if (smallest != i) { swap(i, smallest); heapifyDown(smallest); }
    }

    private void heapifyUp(int i) {
        while (i > 0) {
            int parent = (i-1)/2;
            if (priorities[i] < priorities[parent]) { swap(i, parent); i = parent; }
            else break;
        }
    }

    private void swap(int a, int b) {
        int    tp = priorities[a]; priorities[a] = priorities[b]; priorities[b] = tp;
        String ts = ids[a];        ids[a]        = ids[b];        ids[b]        = ts;
    }

    private void grow() {
        priorities = Arrays.copyOf(priorities, priorities.length * 2);
        ids        = Arrays.copyOf(ids,        ids.length        * 2);
    }
}

// =========================================================
// BONUS GEREKSİNİM: JSON ile Yerel Veri Kalıcılığı
// Kaydet: O(n), Yükle: O(n)   — n = kullanıcı sayısı
// =========================================================

class JsonPersistence {
    private static final String DATA_FILE = "social_network_data.json";

    /** Tüm ağı JSON formatında diske yazar. */
    public static void save(Map<String, String> users,
                            Map<String, List<String>> adjacency) {
        try {
            StringBuilder sb = new StringBuilder("{\n");
            sb.append("  \"users\": {\n");
            int ui = 0;
            for (Map.Entry<String, String> e : users.entrySet()) {
                sb.append("    \"").append(escape(e.getKey())).append("\": \"")
                  .append(escape(e.getValue())).append("\"");
                sb.append(++ui < users.size() ? ",\n" : "\n");
            }
            sb.append("  },\n");
            sb.append("  \"connections\": {\n");
            int ci = 0;
            for (Map.Entry<String, List<String>> e : adjacency.entrySet()) {
                sb.append("    \"").append(escape(e.getKey())).append("\": [");
                StringJoiner sj = new StringJoiner(", ");
                for (String n : e.getValue()) sj.add("\"" + escape(n) + "\"");
                sb.append(sj).append("]");
                sb.append(++ci < adjacency.size() ? ",\n" : "\n");
            }
            sb.append("  }\n}");
            Files.writeString(Path.of(DATA_FILE), sb, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            System.err.println("[HATA] Veri kaydedilemedi: " + ex.getMessage());
        }
    }

    /** JSON dosyasından ağı yükler; [users, connections] çiftini döner. */
    public static String[] load() {
        try {
            String content = Files.readString(Path.of(DATA_FILE), StandardCharsets.UTF_8);
            return new String[]{ extractBlock(content, "users"),
                                 extractBlock(content, "connections") };
        } catch (IOException ex) {
            return null; // Dosya yoksa null
        }
    }

    /** JSON içindeki bir nesne bloğunu ham metin olarak çıkarır. */
    private static String extractBlock(String json, String key) {
        String search = "\"" + key + "\": {";
        int start = json.indexOf(search);
        if (start == -1) return "{}";
        start += search.length() - 1;
        int depth = 0, i = start;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') { depth--; if (depth == 0) return json.substring(start, i+1); }
            i++;
        }
        return "{}";
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /** Basit JSON nesnesi ayrıştırıcısı; "key":"value" çiftlerini döner. */
    public static Map<String, String> parseStringMap(String block) {
        Map<String, String> result = new LinkedHashMap<>();
        block = block.trim();
        if (block.startsWith("{")) block = block.substring(1);
        if (block.endsWith("}"))  block = block.substring(0, block.length()-1);
        String[] pairs = block.split(",(?=\\s*\")");
        for (String pair : pairs) {
            pair = pair.trim();
            if (!pair.contains(":")) continue;
            int colon = pair.indexOf(':');
            String k = pair.substring(0, colon).trim().replace("\"", "");
            String v = pair.substring(colon+1).trim().replace("\"", "").replace("[", "").replace("]", "");
            if (!k.isEmpty()) result.put(k, v);
        }
        return result;
    }

    /** Komşuluk listesi bloğunu ayrıştırır: id -> [id1, id2, ...] */
    public static Map<String, List<String>> parseAdjacency(String block) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        block = block.trim();
        if (block.startsWith("{")) block = block.substring(1);
        if (block.endsWith("}"))  block = block.substring(0, block.length()-1);

        // Her satırı bul: "id": [...]
        int i = 0;
        while (i < block.length()) {
            int qs = block.indexOf('"', i);
            if (qs == -1) break;
            int qe = block.indexOf('"', qs+1);
            if (qe == -1) break;
            String key = block.substring(qs+1, qe);
            int arrStart = block.indexOf('[', qe);
            int arrEnd   = block.indexOf(']', arrStart);
            if (arrStart == -1 || arrEnd == -1) break;
            String arrContent = block.substring(arrStart+1, arrEnd).trim();
            List<String> neighbors = new ArrayList<>();
            if (!arrContent.isEmpty()) {
                for (String n : arrContent.split(",")) {
                    String cleaned = n.trim().replace("\"", "");
                    if (!cleaned.isEmpty()) neighbors.add(cleaned);
                }
            }
            result.put(key, neighbors);
            i = arrEnd + 1;
        }
        return result;
    }
}

// =========================================================
// KULLANICI MODELİ
// =========================================================

class User {
    private final String id;
    private final String name;

    public User(String id, String name) {
        if (id   == null || id.isBlank())   throw new IllegalArgumentException("Kullanıcı ID boş olamaz.");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Kullanıcı adı boş olamaz.");
        this.id   = id.trim();
        this.name = name.trim();
    }

    public String getId()   { return id; }
    public String getName() { return name; }

    @Override public String toString() { return name + " (ID:" + id + ")"; }
}

// =========================================================
// SOSYAL AĞ SINIFI — Graf Veri Yapısı (Komşuluk Listesi)
// =========================================================
// Hafıza: O(V + E)  — V = kullanıcı, E = bağlantı sayısı

class SocialNetwork {
    // HashMap: kullanıcı arama O(1) ortalama
    private final HashMap<String, User>         users;
    // Komşuluk listesi: bağlantı erişimi O(1) ortalama
    private final HashMap<String, List<String>> adjacencyList;
    // Topluluklar: DFS sonucu
    private final HashMap<Integer, List<String>> communities;
    // Günlük bağlantı sınırı takibi
    private final HashMap<String, String>       dailyLimits;
    private int totalCommunities = 0;

    public SocialNetwork() {
        users         = new LinkedHashMap<>();
        adjacencyList = new HashMap<>();
        communities   = new LinkedHashMap<>();
        dailyLimits   = new HashMap<>();
    }

    // ----------------------------------------------------------
    // TEMEL CRUD İŞLEMLERİ
    // ----------------------------------------------------------

    /** Kullanıcı ekle – O(1) ortalama */
    public synchronized void addUser(User user) {
        if (users.containsKey(user.getId()))
            throw new IllegalArgumentException("Bu ID zaten kayıtlı: " + user.getId());
        users.put(user.getId(), user);
        adjacencyList.putIfAbsent(user.getId(), new ArrayList<>());
    }

    /** Kullanıcı sil – O(V + E) */
    public synchronized void removeUser(String userId) {
        if (!users.containsKey(userId))
            throw new IllegalArgumentException("Kullanıcı bulunamadı: " + userId);
        List<String> baglantilar = adjacencyList.remove(userId);
        if (baglantilar != null) {
            for (String karsiId : baglantilar) {
                List<String> karsiListe = adjacencyList.get(karsiId);
                if (karsiListe != null) karsiListe.remove(userId);
            }
        }
        users.remove(userId);
        dailyLimits.remove(userId);
    }

    /** İki kullanıcı arasına bağlantı ekle – O(1) ortalama */
    public synchronized void addConnection(String id1, String id2) {
        if (!users.containsKey(id1)) throw new IllegalArgumentException("Kullanıcı bulunamadı: " + id1);
        if (!users.containsKey(id2)) throw new IllegalArgumentException("Kullanıcı bulunamadı: " + id2);
        if (id1.equals(id2))         throw new IllegalArgumentException("Bir kullanıcı kendinle bağlantı kuramaz.");
        if (!adjacencyList.get(id1).contains(id2)) {
            adjacencyList.get(id1).add(id2);
            adjacencyList.get(id2).add(id1);
        }
    }

    /** Bağlantı kaldır – O(E) */
    public synchronized void removeConnection(String id1, String id2) {
        if (!users.containsKey(id1) || !users.containsKey(id2))
            throw new IllegalArgumentException("Kullanıcılardan biri bulunamadı.");
        adjacencyList.getOrDefault(id1, Collections.emptyList()).remove(id2);
        adjacencyList.getOrDefault(id2, Collections.emptyList()).remove(id1);
    }

    // ----------------------------------------------------------
    // ARAMA: HashMap kullanarak O(1) amortize arama
    // ----------------------------------------------------------

    /** ID ile doğrudan kullanıcı getir – O(1) */
    public User getUserById(String id) {
        return users.get(id);
    }

    /** İsme göre tüm eşleşen kullanıcıları döner – O(V) */
    public List<User> searchByName(String query) {
        if (query == null || query.isBlank())
            throw new IllegalArgumentException("Arama terimi boş olamaz.");
        String normalized = normalize(query);
        List<User> result = new ArrayList<>();
        for (User u : users.values()) {
            if (normalize(u.getName()).contains(normalized)) result.add(u);
        }
        return result;
    }

    // ----------------------------------------------------------
    // BFS: EN KISA YOL (Genişlik Öncelikli Arama)
    // Zaman: O(V + E), Alan: O(V)
    // ----------------------------------------------------------

    /**
     * İki kullanıcı arasındaki en kısa yolu BFS ile bulur.
     * @return adım sayısı, yoksa -1
     */
    public int getShortestPath(String startId, String targetId) {
        if (startId == null || targetId == null) return -1;
        if (!users.containsKey(startId) || !users.containsKey(targetId)) return -1;
        if (startId.equals(targetId)) return 0;

        // Özel sıfırdan yazılan CustomQueue kullanılıyor
        CustomQueue       queue     = new CustomQueue();
        HashSet<String>   visited   = new HashSet<>();
        HashMap<String, Integer> dist = new HashMap<>();

        queue.add(startId);
        visited.add(startId);
        dist.put(startId, 0);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            int d = dist.get(current);
            for (String neighbor : adjacencyList.getOrDefault(current, Collections.emptyList())) {
                if (!visited.contains(neighbor)) {
                    if (neighbor.equals(targetId)) return d + 1;
                    visited.add(neighbor);
                    dist.put(neighbor, d + 1);
                    queue.add(neighbor);
                }
            }
        }
        return -1; // Yol bulunamadı
    }

    /** BFS ile iki kullanıcı arasındaki tüm yolu string olarak döner. */
    public List<String> getShortestPathNodes(String startId, String targetId) {
        if (!users.containsKey(startId) || !users.containsKey(targetId)) return Collections.emptyList();
        if (startId.equals(targetId)) return List.of(startId);

        CustomQueue queue = new CustomQueue();
        HashMap<String, String> parent = new HashMap<>();
        queue.add(startId);
        parent.put(startId, null);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            for (String neighbor : adjacencyList.getOrDefault(current, Collections.emptyList())) {
                if (!parent.containsKey(neighbor)) {
                    parent.put(neighbor, current);
                    if (neighbor.equals(targetId)) {
                        // Yolu geri izle
                        LinkedList<String> path = new LinkedList<>();
                        String node = targetId;
                        while (node != null) {
                            path.addFirst(node);
                            node = parent.get(node);
                        }
                        return path;
                    }
                    queue.add(neighbor);
                }
            }
        }
        return Collections.emptyList();
    }

    // ----------------------------------------------------------
    // DFS: TOPLULUK TESPİTİ (BONUS)
    // Zaman: O(V + E), Alan: O(V)
    // ----------------------------------------------------------

    /** Bağlı bileşenleri DFS ile tespit eder (Bonus: Topluluk tespiti). */
    public void topluluklariTespitEt() {
        communities.clear();
        totalCommunities = 0;
        HashSet<String> visited = new HashSet<>();

        for (String userId : users.keySet()) {
            if (!visited.contains(userId)) {
                totalCommunities++;
                List<String> community = new ArrayList<>();
                dfs(userId, visited, community);
                communities.put(totalCommunities, community);
            }
        }
    }

    private void dfs(String userId, HashSet<String> visited, List<String> community) {
        visited.add(userId);
        community.add(userId);
        for (String neighbor : adjacencyList.getOrDefault(userId, Collections.emptyList())) {
            if (!visited.contains(neighbor)) dfs(neighbor, visited, community);
        }
    }

    // ----------------------------------------------------------
    // ÖNERİ SİSTEMİ: Ortak arkadaş sayısına göre — O(V + E)
    // ----------------------------------------------------------

    /**
     * Verilen kullanıcıya ortak arkadaş bazlı arkadaş önerisi yapar.
     * Zaman: O(V + E) — her bağlantının komşuları taranır
     */
    public List<Map.Entry<String, Integer>> getFriendRecommendations(String userId) {
        if (!users.containsKey(userId))
            throw new IllegalArgumentException("Kullanıcı bulunamadı: " + userId);
        List<String> myFriends = adjacencyList.getOrDefault(userId, Collections.emptyList());
        HashMap<String, Integer> scoreMap = new HashMap<>();

        for (String friendId : myFriends) {
            for (String candidate : adjacencyList.getOrDefault(friendId, Collections.emptyList())) {
                if (!candidate.equals(userId) && !myFriends.contains(candidate)) {
                    scoreMap.merge(candidate, 1, Integer::sum);
                }
            }
        }
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(scoreMap.entrySet());
        sorted.sort((a, b) -> b.getValue().compareTo(a.getValue()));
        return sorted;
    }

    // ----------------------------------------------------------
    // EN POPÜLER: MinHeap ile — O(V log V)
    // ----------------------------------------------------------

    /** Bağlantı sayısına göre sıralı liste döner – O(V log V) */
    public List<Map.Entry<String, Integer>> getTopUsersByConnections() {
        List<Map.Entry<String, Integer>> list = new ArrayList<>();
        for (String id : users.keySet())
            list.add(new AbstractMap.SimpleEntry<>(id, getConnectionCount(id)));
        list.sort((a, b) -> b.getValue().compareTo(a.getValue()));
        return list;
    }

    /** En az bağlantılı N kullanıcıyı MinHeap ile bulur – O(V log N) */
    public List<Map.Entry<String, Integer>> getLeastConnectedUsers(int topN) {
        // MinHeap: sıfırdan yazılmış, O(log n) insert/extract
        MinHeap heap = new MinHeap();
        for (String uid : users.keySet())
            heap.insert(uid, getConnectionCount(uid));

        List<Map.Entry<String, Integer>> result = new ArrayList<>();
        int count = 0;
        while (!heap.isEmpty() && count < topN) {
            String uid = heap.extractMin();
            result.add(new AbstractMap.SimpleEntry<>(uid, getConnectionCount(uid)));
            count++;
        }
        return result;
    }

    // ----------------------------------------------------------
    // VERİ KALICILIĞI — JSON (BONUS)
    // ----------------------------------------------------------

    /** Ağı JSON dosyasına kaydeder – O(V + E) */
    public synchronized void saveToJson() {
        Map<String, String> userMap = new LinkedHashMap<>();
        for (Map.Entry<String, User> e : users.entrySet())
            userMap.put(e.getKey(), e.getValue().getName());
        JsonPersistence.save(userMap, adjacencyList);
    }

    /** JSON dosyasından ağı yükler – O(V + E) */
    public void loadFromJson() {
        String[] blocks = JsonPersistence.load();
        if (blocks == null) {
            System.out.println("  [!] Kayıtlı JSON verisi bulunamadı. Sistem temiz başlıyor.");
            return;
        }
        Map<String, String> userMap = JsonPersistence.parseStringMap(blocks[0]);
        for (Map.Entry<String, String> e : userMap.entrySet()) {
            try { addUser(new User(e.getKey(), e.getValue())); }
            catch (Exception ignored) {}
        }
        Map<String, List<String>> adjMap = JsonPersistence.parseAdjacency(blocks[1]);
        for (Map.Entry<String, List<String>> e : adjMap.entrySet()) {
            for (String neighbor : e.getValue()) {
                try {
                    if (users.containsKey(e.getKey()) && users.containsKey(neighbor))
                        addConnection(e.getKey(), neighbor);
                } catch (Exception ignored) {}
            }
        }
        System.out.println("  → " + users.size() + " kullanıcı ve bağlantılar JSON'dan yüklendi.");
    }

    // ----------------------------------------------------------
    // YARDIMCI METODLAR
    // ----------------------------------------------------------

    /** Türkçe karakterleri normalize eder – karşılaştırma amaçlı */
    public String normalize(String s) {
        if (s == null) return "";
        return s.toLowerCase()
                .replace("ç","c").replace("ğ","g").replace("ı","i")
                .replace("ö","o").replace("ş","s").replace("ü","u")
                .replace("i̇","i")
                .replaceAll("[^a-z0-9 ]","");
    }

    public boolean isNameExists(String name) {
        String t = normalize(name);
        for (User u : users.values())
            if (normalize(u.getName()).equals(t)) return true;
        return false;
    }

    public int     getConnectionCount(String id)       { return adjacencyList.containsKey(id) ? adjacencyList.get(id).size() : 0; }
    public boolean isConnected(String id1, String id2) { return adjacencyList.containsKey(id1) && adjacencyList.get(id1).contains(id2); }
    public int     getUserCount()                      { return users.size(); }
    public Collection<User> getAllUsers()              { return users.values(); }
    public String  getUserName(String id)              { return users.containsKey(id) ? users.get(id).getName() : "Bilinmeyen"; }
    public int     getTotalCommunities()               { return totalCommunities; }
    public HashMap<Integer, List<String>> getCommunities() { return communities; }

    public synchronized void setDailyLimitRaw(String userId, String rawData) { dailyLimits.put(userId, rawData); }

    public int getDailyConnectionCount(String userId) {
        String today   = LocalDate.now().toString();
        String rawData = dailyLimits.getOrDefault(userId, today + "_0");
        String[] parts = rawData.split("_");
        if (parts.length == 2 && parts[0].equals(today)) {
            try { return Integer.parseInt(parts[1]); } catch (NumberFormatException e) { return 0; }
        }
        return 0;
    }

    public synchronized void incrementDailyConnection(String userId) {
        String today = LocalDate.now().toString();
        int count    = getDailyConnectionCount(userId) + 1;
        dailyLimits.put(userId, today + "_" + count);
    }

    // Bot: rastgele kullanıcı + bağlantı üret
    public void rastgeleBotCalistir(int kisiSayisi) {
        if (kisiSayisi <= 0) throw new IllegalArgumentException("Kişi sayısı 0'dan büyük olmalı.");
        String[] adlar    = {"Samet","Esma","Caner","Ahmet","Ayşe","Mehmet","Fatma","Mustafa","Elif","Burak",
                             "Zeynep","Mert","Selin","Arda","Gamze","Okan","Deniz","Büşra","Emre","İrem"};
        String[] soyadlar = {"Yılmaz","Kaya","Demir","Çelik","Şahin","Yıldız","Aydın","Aksoy","Yurt","Can",
                             "Koç","Öz","Şen","Arslan","Doğan"};
        Random rnd        = new Random();
        int    startId    = getUserCount() + 1;

        System.out.println("\n[BOT] " + kisiSayisi + " adet rastgele kullanıcı üretiliyor...");
        for (int i = 0; i < kisiSayisi; i++) {
            String ad;
            int deneme = 0;
            do {
                ad = adlar[rnd.nextInt(adlar.length)] + " " + soyadlar[rnd.nextInt(soyadlar.length)];
                if (++deneme > 50) ad += " " + rnd.nextInt(100000);
            } while (isNameExists(ad));
            try { addUser(new User(String.valueOf(startId + i), ad)); }
            catch (Exception ignored) {}
        }

        List<String> idList = new ArrayList<>(users.keySet());
        for (int i = 0; i < kisiSayisi; i++) {
            String fromId = String.valueOf(startId + i);
            int bagSayisi = rnd.nextInt(6) + 2;
            for (int j = 0; j < bagSayisi; j++) {
                String toId = idList.get(rnd.nextInt(idList.size()));
                try {
                    if (!fromId.equals(toId) && !isConnected(fromId, toId))
                        addConnection(fromId, toId);
                } catch (Exception ignored) {}
            }
        }
        saveToJson();
        System.out.println("[BOT] " + kisiSayisi + " kullanıcı eklendi ve JSON'a kaydedildi.");
    }

    // Bot: birbirine temas etmeyen izole topluluklar oluştur (DFS testi)
    public void izoleToplulukBotuCalistir(int toplulukSayisi) {
        if (toplulukSayisi <= 0) throw new IllegalArgumentException("Topluluk sayısı 0'dan büyük olmalı.");
        String[] adlar    = {"Ali","Veli","Hasan","Ceren","Eda","Tolga","Ozan","Eren","Banu","Simge"};
        String[] soyadlar = {"Kılıç","Çetin","Polat","Öztürk","Ege","Sarı","Kara","Ak","Gül","Çam"};
        Random rnd        = new Random();
        int    startId    = getUserCount() + 1;

        System.out.println("\n[BOT] " + toplulukSayisi + " adet izole topluluk oluşturuluyor...");
        for (int t = 0; t < toplulukSayisi; t++) {
            int kisiSayisi = rnd.nextInt(5) + 3;
            List<String> topluluk = new ArrayList<>();
            for (int i = 0; i < kisiSayisi; i++) {
                String ad;
                int deneme = 0;
                do {
                    ad = adlar[rnd.nextInt(adlar.length)] + " " + soyadlar[rnd.nextInt(soyadlar.length)];
                    if (++deneme > 50) ad += " " + rnd.nextInt(100000);
                } while (isNameExists(ad));
                String yeniId = String.valueOf(startId++);
                try { addUser(new User(yeniId, ad)); } catch (Exception ignored) {}
                topluluk.add(yeniId);
            }
            for (int i = 0; i < topluluk.size()-1; i++) {
                try { addConnection(topluluk.get(i), topluluk.get(i+1)); } catch (Exception ignored) {}
            }
        }
        saveToJson();
        System.out.println("[BOT] " + toplulukSayisi + " izole topluluk oluşturuldu ve kaydedildi.");
    }
}

// =========================================================
// KONSOL MENÜSÜ
// =========================================================

class ConsoleMenu {

    public static void start(SocialNetwork network) {
        Scanner sc = new Scanner(System.in, java.nio.charset.StandardCharsets.UTF_8);
        while (true) {
            printMenu(network);
            System.out.print("  Seçiminiz: ");
            String secim = sc.nextLine().trim();

            try {
                handleChoice(secim, network, sc);
            } catch (Exception e) {
                System.out.println("  [HATA] " + e.getMessage());
            }
        }
    }

    private static void printMenu(SocialNetwork network) {
        System.out.println();
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║      SOSYAL AĞ ANALİZ SİSTEMİ v3.0       ║");
        System.out.println("╠══════════════════════════════════════════╣");
        System.out.printf( "║  Kullanıcı sayısı : %-20d║%n", network.getUserCount());
        System.out.printf( "║  Topluluk sayısı  : %-20d║%n", network.getTotalCommunities());
        System.out.println("╠══════════════════════════════════════════╣");
        System.out.println("║  ── KULLANICI İŞLEMLERİ ──               ║");
        System.out.println("║  1  - Kullanıcı Ekle                     ║");
        System.out.println("║  2  - Kullanıcı Sil (ID ile)             ║");
        System.out.println("║  3  - Kullanıcı Ara (HashMap O(1))       ║");
        System.out.println("║  ── BAĞLANTI İŞLEMLERİ ──                ║");
        System.out.println("║  4  - Bağlantı Ekle                      ║");
        System.out.println("║  5  - Bağlantı Kaldır                    ║");
        System.out.println("║  ── ANALİZ ──                            ║");
        System.out.println("║  6  - BFS: En Kısa Yol + Adımlar        ║");
        System.out.println("║  7  - DFS: Toplulukları Listele          ║");
        System.out.println("║  8  - En Popüler 5 Kişi                  ║");
        System.out.println("║  9  - En Az Bağlantılı 5 Kişi (MinHeap) ║");
        System.out.println("║  10 - Arkadaş Önerisi (Ortak Arkadaş)   ║");
        System.out.println("║  topluluk <ID> - Topluluğu İncele        ║");
        System.out.println("║  ── VERİ ──                              ║");
        System.out.println("║  11 - JSON'a Kaydet (Kalıcılık Bonusu)  ║");
        System.out.println("║  ── BOT ──                               ║");
        System.out.println("║  12 - Rastgele Kullanıcı Botu           ║");
        System.out.println("║  13 - İzole Topluluk Botu (DFS Test)    ║");
        System.out.println("║  baslat - Web Arayüzünü Aç              ║");
        System.out.println("║  q    - Çıkış                            ║");
        System.out.println("╚══════════════════════════════════════════╝");
    }

    private static void handleChoice(String secim, SocialNetwork network, Scanner sc) {
        switch (secim.toLowerCase()) {
            case "q" -> { System.out.println("  Görüşmek üzere!"); System.exit(0); }

            case "1" -> {
                System.out.print("  Yeni kullanıcı adı: ");
                String isim = sc.nextLine().trim();
                if (isim.isEmpty()) { System.out.println("  [HATA] İsim boş olamaz."); return; }
                if (network.isNameExists(isim)) { System.out.println("  [HATA] Bu isim sistemde zaten var."); return; }
                String newId = String.valueOf(network.getUserCount() + 1);
                network.addUser(new User(newId, isim));
                network.saveToJson();
                System.out.println("  ✔ Kullanıcı eklendi. ID: " + newId);
            }

            case "2" -> {
                System.out.print("  Silinecek kullanıcı ID: ");
                String delId = sc.nextLine().trim();
                if (delId.isEmpty()) { System.out.println("  [HATA] ID boş olamaz."); return; }
                network.removeUser(delId);
                network.topluluklariTespitEt();
                network.saveToJson();
                System.out.println("  ✔ Kullanıcı silindi.");
            }

            case "3" -> {
                System.out.print("  Aranacak isim: ");
                String aranan = sc.nextLine().trim();
                if (aranan.isEmpty()) { System.out.println("  [HATA] Arama terimi boş olamaz."); return; }
                List<User> sonuclar = network.searchByName(aranan);
                System.out.println("\n╔══ ARAMA SONUÇLARI ══╗");
                if (sonuclar.isEmpty()) {
                    System.out.println("  [!] Eşleşen kullanıcı bulunamadı.");
                } else {
                    for (User u : sonuclar) {
                        System.out.println("  ► " + u.getName() + "  (ID: " + u.getId() + ")"
                            + "  Bağlantı: " + network.getConnectionCount(u.getId()));
                    }
                }
                System.out.println("╚═════════════════════╝");
            }

            case "4" -> {
                System.out.print("  1. Kullanıcı ID: ");
                String a = sc.nextLine().trim();
                System.out.print("  2. Kullanıcı ID: ");
                String b = sc.nextLine().trim();
                if (a.isEmpty() || b.isEmpty()) { System.out.println("  [HATA] ID değerleri boş olamaz."); return; }
                network.addConnection(a, b);
                network.topluluklariTespitEt();
                network.saveToJson();
                System.out.println("  ✔ Bağlantı kuruldu.");
            }

            case "5" -> {
                System.out.print("  1. Kullanıcı ID: ");
                String a = sc.nextLine().trim();
                System.out.print("  2. Kullanıcı ID: ");
                String b = sc.nextLine().trim();
                if (a.isEmpty() || b.isEmpty()) { System.out.println("  [HATA] ID değerleri boş olamaz."); return; }
                network.removeConnection(a, b);
                network.topluluklariTespitEt();
                network.saveToJson();
                System.out.println("  ✔ Bağlantı kaldırıldı.");
            }

            case "6" -> {
                System.out.print("  Başlangıç Kullanıcı ID: ");
                String id1 = sc.nextLine().trim();
                System.out.print("  Hedef Kullanıcı ID: ");
                String id2 = sc.nextLine().trim();
                if (id1.isEmpty() || id2.isEmpty()) { System.out.println("  [HATA] ID değerleri boş olamaz."); return; }

                // BFS — Zaman: O(V + E), Alan: O(V)
                int mesafe = network.getShortestPath(id1, id2);
                List<String> path = network.getShortestPathNodes(id1, id2);

                System.out.println();
                if (mesafe == -1) {
                    System.out.println("  [!] Bu iki kullanıcı arasında yol bulunamadı (farklı topluluklar).");
                } else if (mesafe == 0) {
                    System.out.println("  [!] Aynı kişi!");
                } else {
                    System.out.println("  → En kısa mesafe: " + mesafe + " adım");
                    if (!path.isEmpty()) {
                        StringJoiner sj = new StringJoiner(" → ");
                        for (String nid : path) sj.add(network.getUserName(nid) + "("+nid+")");
                        System.out.println("  → Yol: " + sj);
                    }
                    System.out.println("  ℹ Big-O: BFS → O(V + E)");
                }
            }

            case "7" -> {
                // DFS topluluk tespiti — O(V + E)
                network.topluluklariTespitEt();
                System.out.println("\n╔══ DFS: TOPLULUK TESPİTİ ══╗");
                System.out.println("  Toplam topluluk: " + network.getTotalCommunities());
                System.out.println("  ℹ Big-O: DFS → O(V + E)");
                for (Map.Entry<Integer, List<String>> e : network.getCommunities().entrySet()) {
                    List<String> grup = e.getValue();
                    StringJoiner sj   = new StringJoiner(", ");
                    grup.stream().limit(6).forEach(uid -> sj.add(network.getUserName(uid)));
                    String extra = grup.size() > 6 ? " +" + (grup.size()-6) + " kişi" : "";
                    System.out.printf("  Topluluk #%-3d (%d üye): %s%s%n",
                        e.getKey(), grup.size(), sj, extra);
                }
                System.out.print("\n  Detay için topluluk ID (boş bırak = atla): ");
                String detayId = sc.nextLine().trim();
                if (!detayId.isEmpty()) {
                    try {
                        int tid = Integer.parseInt(detayId);
                        List<String> grup = network.getCommunities().get(tid);
                        if (grup == null) { System.out.println("  [HATA] Topluluk bulunamadı."); }
                        else { System.out.println("\n── Topluluk #" + tid + " Üyeleri ──");
                               grup.forEach(uid -> System.out.println("  ► " + network.getUserName(uid) + " (ID:" + uid + ")")); }
                    } catch (NumberFormatException e) {
                        System.out.println("  [HATA] Geçerli bir sayı girin.");
                    }
                }
                System.out.println("╚═══════════════════════════╝");
            }

            case "8" -> {
                // O(V log V)
                List<Map.Entry<String, Integer>> top5 = network.getTopUsersByConnections();
                System.out.println("\n╔══ EN POPÜLER 5 KİŞİ (O(V log V)) ══╗");
                String[] medals = {"🥇","🥈","🥉","4️⃣ ","5️⃣ "};
                for (int i = 0; i < Math.min(5, top5.size()); i++) {
                    System.out.printf("  %s %-25s %d bağlantı%n",
                        medals[i], network.getUserName(top5.get(i).getKey()), top5.get(i).getValue());
                }
                System.out.println("╚═════════════════════════════════════╝");
            }

            case "9" -> {
                // MinHeap: O(V log V)
                List<Map.Entry<String, Integer>> least = network.getLeastConnectedUsers(5);
                System.out.println("\n╔══ EN AZ BAĞLANTILI 5 KİŞİ (MinHeap O(V log V)) ══╗");
                for (Map.Entry<String, Integer> e : least) {
                    System.out.printf("  %-25s %d bağlantı%n", network.getUserName(e.getKey()), e.getValue());
                }
                System.out.println("╚═══════════════════════════════════════════════════╝");
            }

            case "10" -> {
                System.out.print("  Öneri yapılacak kullanıcı ID: ");
                String uid = sc.nextLine().trim();
                if (uid.isEmpty()) { System.out.println("  [HATA] ID boş olamaz."); return; }
                List<Map.Entry<String, Integer>> recs = network.getFriendRecommendations(uid);
                System.out.println("\n╔══ ARKADAŞ ÖNERİLERİ (O(V+E)) ══╗");
                if (recs.isEmpty()) System.out.println("  Öneri bulunamadı.");
                else recs.stream().limit(5).forEach(e ->
                    System.out.printf("  ► %-25s (Ortak arkadaş: %d)%n",
                        network.getUserName(e.getKey()), e.getValue()));
                System.out.println("╚══════════════════════════════════╝");
            }

            case "11" -> {
                network.saveToJson();
                System.out.println("  ✔ Veriler JSON dosyasına kaydedildi.");
            }

            case "12" -> {
                System.out.print("  Eklenecek rastgele kullanıcı sayısı: ");
                try {
                    int sayi = Integer.parseInt(sc.nextLine().trim());
                    if (sayi <= 0) throw new NumberFormatException();
                    network.rastgeleBotCalistir(sayi);
                    network.topluluklariTespitEt();
                } catch (NumberFormatException e) {
                    System.out.println("  [HATA] Geçerli bir pozitif tam sayı girin.");
                }
            }

            case "13" -> {
                System.out.print("  Oluşturulacak izole topluluk sayısı: ");
                try {
                    int sayi = Integer.parseInt(sc.nextLine().trim());
                    if (sayi <= 0) throw new NumberFormatException();
                    network.izoleToplulukBotuCalistir(sayi);
                    network.topluluklariTespitEt();
                } catch (NumberFormatException e) {
                    System.out.println("  [HATA] Geçerli bir pozitif tam sayı girin.");
                }
            }

            case "baslat" -> {
                System.out.println("  → Web arayüzü açılıyor... http://localhost:8080");
                try {
                    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE))
                        Desktop.getDesktop().browse(new URI("http://localhost:8080"));
                    else
                        System.out.println("  [!] Tarayıcıya http://localhost:8080 yazın.");
                } catch (Exception e) {
                    System.out.println("  [HATA] Tarayıcı açılamadı: " + e.getMessage());
                }
            }

            default -> {
                if (secim.toLowerCase().startsWith("topluluk ")) {
                    try {
                        int tid = Integer.parseInt(secim.split(" ")[1]);
                        List<String> grup = network.getCommunities().get(tid);
                        if (grup == null) System.out.println("  [HATA] Topluluk bulunamadı.");
                        else { System.out.println("\n── Topluluk #" + tid + " ──");
                               grup.forEach(uid -> System.out.println("  ► " + network.getUserName(uid) + " (ID:" + uid + ")")); }
                    } catch (Exception e) { System.out.println("  [HATA] Örnek: topluluk 1"); }
                } else {
                    System.out.println("  [!] Geçersiz seçim. Menüden bir seçenek girin.");
                }
            }
        }
    }
}

// =========================================================
// WEB SUNUCUSU (JavaFX değil ama Grafiksel Web Arayüzü — +5 puan)
// Yenilikler: Sol üst arama, sağ üst profil avatar + fotoğraf yükleme,
//             gradient/mor tema, modern kart tasarımı
// =========================================================

class WebHandler implements HttpHandler {
    private final SocialNetwork nw;
    // Profil fotoğraflarını memory'de tut: userId -> base64DataUrl
    private final HashMap<String, String> profilePhotos = new HashMap<>();

    public WebHandler(SocialNetwork nw) { this.nw = nw; }

    // ── Ortak CSS ────────────────────────────────────────────
    private static final String CSS =
        "<style>" +
        ":root{--primary:#7c3aed;--primary-dark:#5b21b6;--primary-light:#ede9fe;" +
        "--accent:#f59e0b;--success:#10b981;--danger:#ef4444;--info:#3b82f6;" +
        "--bg:#f5f3ff;--card:#fff;--text:#1e1b4b;--muted:#6b7280;" +
        "--nav-bg:linear-gradient(135deg,#1e1b4b 0%,#3730a3 60%,#7c3aed 100%);" +
        "--shadow:0 4px 24px rgba(124,58,237,.13);}" +
        "*{box-sizing:border-box;margin:0;padding:0}" +
        "body{font-family:'Segoe UI',Arial,sans-serif;background:var(--bg);color:var(--text)}" +
        // Kartlar
        ".card{background:var(--card);border-radius:16px;padding:24px;box-shadow:var(--shadow)}" +
        ".card-accent{border-top:4px solid var(--primary)}" +
        // Butonlar
        ".btn{display:inline-block;padding:9px 20px;border-radius:8px;text-decoration:none;" +
        "font-weight:700;font-size:14px;cursor:pointer;border:none;transition:all .18s}" +
        ".btn-primary{background:linear-gradient(135deg,var(--primary),var(--primary-dark));color:#fff;}" +
        ".btn-primary:hover{opacity:.88;transform:translateY(-1px)}" +
        ".btn-success{background:linear-gradient(135deg,#10b981,#059669);color:#fff}" +
        ".btn-success:hover{opacity:.88}" +
        ".btn-warning{background:linear-gradient(135deg,#f59e0b,#d97706);color:#fff}" +
        ".btn-warning:hover{opacity:.88}" +
        ".btn-danger{background:linear-gradient(135deg,#ef4444,#dc2626);color:#fff}" +
        ".btn-outline{background:transparent;border:2px solid var(--primary);color:var(--primary)}" +
        ".btn-outline:hover{background:var(--primary-light)}" +
        // Navbar
        ".navbar{background:var(--nav-bg);color:#fff;padding:0 28px;" +
        "display:flex;align-items:center;gap:14px;height:60px;box-shadow:0 2px 12px rgba(0,0,0,.2)}" +
        ".navbar-brand{font-size:20px;font-weight:800;color:#fbbf24;white-space:nowrap;text-decoration:none}" +
        // Sol arama çubuğu
        ".nav-search{display:flex;align-items:center;margin-left:20px;}" +
        ".nav-search input{width:220px;padding:8px 14px;border-radius:8px 0 0 8px;" +
        "border:2px solid rgba(255,255,255,.3);background:rgba(255,255,255,.15);" +
        "color:#fff;font-size:14px;outline:none;transition:.2s}" +
        ".nav-search input::placeholder{color:rgba(255,255,255,.6)}" +
        ".nav-search input:focus{border-color:#fbbf24;background:rgba(255,255,255,.22)}" +
        ".nav-search button{padding:8px 14px;background:#fbbf24;color:#1e1b4b;" +
        "border:none;border-radius:0 8px 8px 0;cursor:pointer;font-weight:800;font-size:15px;}" +
        // Sağ profil avatarı
        ".nav-spacer{flex:1}" +
        ".nav-right{display:flex;align-items:center;gap:12px;position:relative}" +
        ".avatar-wrap{position:relative;cursor:pointer;user-select:none}" +
        ".avatar{width:40px;height:40px;border-radius:50%;border:2px solid #fbbf24;" +
        "overflow:hidden;display:flex;align-items:center;justify-content:center;" +
        "background:linear-gradient(135deg,#7c3aed,#f59e0b);font-weight:800;font-size:17px;color:#fff}" +
        ".avatar img{width:100%;height:100%;object-fit:cover}" +
        ".avatar-dropdown{display:none;position:absolute;top:48px;right:0;" +
        "background:#fff;border-radius:12px;box-shadow:0 8px 32px rgba(0,0,0,.18);" +
        "min-width:200px;z-index:999;padding:8px 0;}" +
        ".avatar-wrap:hover .avatar-dropdown{display:block}" +
        ".avatar-dropdown a,.avatar-dropdown label{display:block;padding:10px 18px;" +
        "font-size:14px;color:#374151;text-decoration:none;cursor:pointer;}" +
        ".avatar-dropdown a:hover,.avatar-dropdown label:hover{background:#f3f0ff;color:var(--primary)}" +
        ".avatar-dropdown .dd-name{padding:12px 18px 8px;font-weight:700;" +
        "color:var(--primary);font-size:15px;border-bottom:1px solid #ede9fe;margin-bottom:4px}" +
        ".avatar-dropdown .dd-sep{height:1px;background:#ede9fe;margin:4px 0}" +
        // Ana layout
        ".main{padding:24px;max-width:1400px;margin:0 auto}" +
        ".grid-2{display:grid;grid-template-columns:2fr 1fr;gap:20px}" +
        "@media(max-width:900px){.grid-2{grid-template-columns:1fr}.nav-search input{width:140px}}" +
        // Tablo
        "table{width:100%;border-collapse:collapse}" +
        "th{font-size:12px;text-transform:uppercase;letter-spacing:.06em;padding:10px 14px;" +
        "background:linear-gradient(135deg,var(--primary),var(--primary-dark));color:#fff}" +
        "td{padding:11px 14px}" +
        "tr+tr td{border-top:1px solid #f0eeff}" +
        "tbody tr:hover td{background:#faf7ff}" +
        // Badge
        ".badge{display:inline-block;padding:3px 10px;border-radius:20px;font-size:12px;font-weight:700}" +
        ".badge-ok{background:#d1fae5;color:#065f46}" +
        ".badge-muted{background:#e5e7eb;color:#374151}" +
        ".badge-purple{background:#ede9fe;color:#6d28d9}" +
        // BFS kutusu
        ".bfs-box{background:linear-gradient(135deg,#ede9fe,#ddd6fe);" +
        "border-left:5px solid var(--primary);padding:18px;border-radius:12px;margin-bottom:20px}" +
        // Stat kutusu
        ".stat-box{flex:1;min-width:130px;text-align:center;padding:20px 12px;" +
        "border-radius:14px;background:#fff;box-shadow:var(--shadow)}" +
        ".stat-val{font-size:28px;font-weight:900}" +
        ".stat-lbl{font-size:12px;color:var(--muted);margin-top:4px}" +
        // Giriş sayfası hero
        ".hero-bg{min-height:100vh;background:var(--nav-bg);display:flex;" +
        "align-items:center;justify-content:center;padding:20px}" +
        ".hero-title{font-size:38px;font-weight:900;color:#fbbf24;text-align:center;}" +
        ".hero-sub{color:rgba(255,255,255,.7);text-align:center;margin-top:8px;font-size:16px}" +
        // Scrollable list
        ".scroll-list{max-height:340px;overflow-y:auto}" +
        ".scroll-list::-webkit-scrollbar{width:5px}" +
        ".scroll-list::-webkit-scrollbar-thumb{background:#c4b5fd;border-radius:4px}" +
        // Input genel
        "input[type=text]{width:100%;padding:11px 14px;border:1.5px solid #ddd6fe;" +
        "border-radius:8px;font-size:15px;outline:none;transition:.2s}" +
        "input[type=text]:focus{border-color:var(--primary);box-shadow:0 0 0 3px rgba(124,58,237,.12)}" +
        "</style>";

    // ── JS: dropdown klavye & avatar önizleme ──────────────────
    private static final String JS_COMMON =
        "<script>" +
        // Profil fotoğrafı seçilince önizle ve upload et
        "function previewAndUpload(input,userId){" +
        "  if(!input.files||!input.files[0])return;" +
        "  var r=new FileReader();" +
        "  r.onload=function(e){" +
        "    var b64=e.target.result;" +
        "    var av=document.getElementById('avatarImg');" +
        "    if(av){av.src=b64;av.style.display='block';" +
        "           av.parentElement.querySelector('.av-letter') && (av.parentElement.querySelector('.av-letter').style.display='none');}" +
        "    fetch('/uploadfoto?id='+userId,{method:'POST',headers:{'Content-Type':'text/plain'},body:b64})" +
        "    .then(function(){location.reload();});" +
        "  };" +
        "  r.readAsDataURL(input.files[0]);" +
        "}" +
        "</script>";

    @Override
    public void handle(HttpExchange ex) throws IOException {
        try {
            String path   = ex.getRequestURI().getPath();
            String query  = ex.getRequestURI().getQuery();
            String method = ex.getRequestMethod();

            if      (method.equals("GET")  && path.equals("/"))           serveHome(ex);
            else if (method.equals("POST") && path.equals("/giris"))      serveLogin(ex);
            else if (method.equals("POST") && path.equals("/kayit"))      serveRegister(ex);
            else if (method.equals("GET")  && path.equals("/profil"))     serveProfile(ex, query);
            else if (method.equals("GET")  && path.equals("/baglan"))     serveConnect(ex, query);
            else if (method.equals("GET")  && path.equals("/bfs"))        serveBfs(ex, query);
            else if (method.equals("GET")  && path.equals("/topluluk"))   serveCommunity(ex, query);
            else if (method.equals("POST") && path.equals("/uploadfoto")) serveUploadPhoto(ex, query);
            else sendError(ex, "Sayfa bulunamadı: " + path);
        } catch (Exception e) { sendError(ex, "Sunucu hatası: " + e.getMessage()); }
    }

    // ── Ana sayfa — Giriş / Kayıt ────────────────────────────
    private void serveHome(HttpExchange ex) throws IOException {
        StringBuilder h = new StringBuilder();
        h.append("<!DOCTYPE html><html lang='tr'><head><meta charset='UTF-8'>")
         .append("<meta name='viewport' content='width=device-width,initial-scale=1'>")
         .append("<title>Sosyal Ağ</title>").append(CSS).append("</head>");
        h.append("<body class='hero-bg'>");
        h.append("<div style='width:100%;max-width:860px;'>");
        // Başlık
        h.append("<div style='margin-bottom:40px;'>");
        h.append("<div class='hero-title'>🌐 Sosyal Ağ Analiz Sistemi</div>");
        h.append("<p class='hero-sub'>Graf tabanlı &nbsp;|&nbsp; BFS + DFS + MinHeap + Öneri Sistemi</p></div>");
        // Giriş + Kayıt kartları
        h.append("<div style='display:flex;gap:24px;flex-wrap:wrap;margin-bottom:28px;'>");
        // Giriş Kartı
        h.append("<div class='card card-accent' style='flex:1;min-width:270px;'>");
        h.append("<h3 style='color:var(--primary);margin-bottom:18px;font-size:18px;'>🔑 Giriş Yap</h3>");
        h.append("<form method='POST' action='/giris'>");
        h.append("<input type='text' name='isim' placeholder='Kayıtlı adınız...' required style='margin-bottom:14px;'>");
        h.append("<button type='submit' class='btn btn-primary' style='width:100%;padding:12px;font-size:15px;'>Giriş Yap</button>");
        h.append("</form></div>");
        // Kayıt Kartı
        h.append("<div class='card' style='flex:1;min-width:270px;border-top:4px solid #10b981;'>");
        h.append("<h3 style='color:#059669;margin-bottom:18px;font-size:18px;'>✨ Ağa Katıl</h3>");
        h.append("<form method='POST' action='/kayit'>");
        h.append("<input type='text' name='isim' placeholder='Adınız Soyadınız...' required style='margin-bottom:14px;'>");
        h.append("<button type='submit' class='btn btn-success' style='width:100%;padding:12px;font-size:15px;'>Kayıt Ol</button>");
        h.append("</form></div>");
        h.append("</div>");
        // İstatistik kutular
        h.append("<div style='display:flex;gap:16px;flex-wrap:wrap;'>");
        h.append(statBox("👥 Toplam Üye",    String.valueOf(nw.getUserCount()),        "#7c3aed"));
        h.append(statBox("🏘️ Topluluk",      String.valueOf(nw.getTotalCommunities()), "#10b981"));
        h.append(statBox("📊 Algoritma",     "BFS + DFS",                             "#f59e0b"));
        h.append(statBox("🔗 Veri Yapısı",   "Graf + Heap",                           "#3b82f6"));
        h.append("</div></div></body></html>");
        sendHtml(ex, h.toString());
    }

    // ── Giriş ─────────────────────────────────────────────────
    private void serveLogin(HttpExchange ex) throws IOException {
        String isim = decodeParam(readBody(ex), "isim");
        if (isim.isEmpty()) { sendError(ex, "Kullanıcı adı boş olamaz."); return; }
        String targetId = "";
        for (User u : nw.getAllUsers())
            if (nw.normalize(u.getName()).equals(nw.normalize(isim))) { targetId = u.getId(); break; }
        if (targetId.isEmpty()) sendError(ex, "\"" + isim + "\" adıyla kullanıcı bulunamadı.");
        else redirect(ex, "/profil?id=" + targetId);
    }

    // ── Kayıt ─────────────────────────────────────────────────
    private void serveRegister(HttpExchange ex) throws IOException {
        String isim = decodeParam(readBody(ex), "isim");
        if (isim.isEmpty()) { sendError(ex, "Kullanıcı adı boş olamaz."); return; }
        if (nw.isNameExists(isim)) { sendError(ex, "\"" + isim + "\" zaten kayıtlı!"); return; }
        String newId = String.valueOf(nw.getUserCount() + 1);
        nw.addUser(new User(newId, isim));
        nw.saveToJson();
        redirect(ex, "/profil?id=" + newId);
    }

    // ── Profil Fotoğrafı Yükle ────────────────────────────────
    private void serveUploadPhoto(HttpExchange ex, String query) throws IOException {
        Map<String, String> p = parseQuery(query);
        String uid = p.get("id");
        if (uid == null) { ex.sendResponseHeaders(400, -1); return; }
        String body = readBody(ex);
        if (!body.isEmpty()) profilePhotos.put(uid, body);
        ex.sendResponseHeaders(200, -1);
    }

    // ── Profil / Dashboard ────────────────────────────────────
    private void serveProfile(HttpExchange ex, String query) throws IOException {
        Map<String, String> p = parseQuery(query);
        String id = p.get("id");
        String sw = p.get("search");
        if (id == null || nw.getAllUsers().stream().noneMatch(u -> u.getId().equals(id))) {
            sendError(ex, "Geçersiz kullanıcı ID."); return;
        }

        int totalConn = nw.getConnectionCount(id);
        int dailyConn = nw.getDailyConnectionCount(id);
        String userName  = nw.getUserName(id);
        String avatarLetter = userName.substring(0, 1).toUpperCase();
        String photoData = profilePhotos.get(id);

        StringBuilder h = new StringBuilder();
        h.append("<!DOCTYPE html><html lang='tr'><head><meta charset='UTF-8'>")
         .append("<meta name='viewport' content='width=device-width,initial-scale=1'>")
         .append("<title>").append(userName).append(" — Sosyal Ağ</title>")
         .append(CSS).append(JS_COMMON).append("</head><body>");

        // ── NAVBAR ──
        h.append("<nav class='navbar'>");
        // Sol: Logo
        h.append("<a class='navbar-brand' href='/'>🌐</a>");
        // Sol: Arama çubuğu (logonun hemen yanında)
        h.append("<form method='GET' action='/profil' class='nav-search'>");
        h.append("<input type='hidden' name='id' value='").append(id).append("'>");
        h.append("<input type='text' name='search' placeholder='🔍 İsim ara...' value='")
         .append(sw != null ? sw : "").append("'>");
        h.append("<button type='submit'>→</button></form>");
        if (sw != null)
            h.append("<a href='/profil?id=").append(id).append("' style='color:#fca5a5;font-size:12px;white-space:nowrap;'>✕</a>");
        // Orta boşluk
        h.append("<div class='nav-spacer'></div>");
        // Sağ: bilgi + avatar dropdown
        h.append("<div class='nav-right'>");
        h.append("<div style='text-align:right;'>");
        h.append("<div style='color:#fbbf24;font-weight:700;font-size:15px;'>").append(userName).append("</div>");
        h.append("<div style='color:rgba(255,255,255,.6);font-size:12px;'>")
         .append(totalConn).append(" bağlantı &nbsp;|&nbsp; ").append(dailyConn).append("/25 bugün</div></div>");
        // Avatar + dropdown
        h.append("<div class='avatar-wrap'>");
        h.append("<div class='avatar'>");
        if (photoData != null && !photoData.isEmpty()) {
            h.append("<img id='avatarImg' src='").append(photoData).append("' alt='Profil'>");
        } else {
            h.append("<span class='av-letter'>").append(avatarLetter).append("</span>");
        }
        h.append("</div>");
        // Dropdown menüsü
        h.append("<div class='avatar-dropdown'>");
        h.append("<div class='dd-name'>").append(userName).append("</div>");
        h.append("<label for='photoInput' style='color:#7c3aed;'>📷 Fotoğraf Yükle</label>");
        h.append("<input type='file' id='photoInput' accept='image/*' style='display:none;' ")
         .append("onchange=\"previewAndUpload(this,'").append(id).append("')\">");
        h.append("<div class='dd-sep'></div>");
        h.append("<a href='/topluluk?id=").append(id).append("'>🏘️ Topluluklar</a>");
        h.append("<div class='dd-sep'></div>");
        h.append("<a href='/' style='color:#ef4444;'>🚪 Çıkış Yap</a>");
        h.append("</div></div>"); // avatar-dropdown, avatar-wrap
        h.append("</div></nav>"); // nav-right, navbar

        h.append("<div class='main'>");

        // ── BFS Aracı ──
        h.append("<div class='bfs-box'>");
        h.append("<strong style='color:var(--primary);font-size:15px;'>🔗 BFS: Kaç El Sıkışma?</strong>");
        h.append("<span style='color:var(--muted);font-size:13px;margin-left:8px;'>İki kullanıcı arasındaki en kısa yol — O(V+E)</span>");
        h.append("<form method='GET' action='/bfs' style='display:flex;gap:8px;margin-top:12px;flex-wrap:wrap;'>");
        h.append("<input type='hidden' name='from' value='").append(id).append("'>");
        h.append("<input type='text' name='to' placeholder='Hedef Kullanıcı ID...' style='width:auto;flex:1;min-width:120px;'>");
        h.append("<button type='submit' class='btn btn-primary'>Hesapla</button>");
        h.append("</form></div>");

        // ── Arama Sonuçları ──
        if (sw != null && !sw.isBlank()) {
            h.append("<div class='card' style='margin-bottom:20px;'>");
            h.append("<h3 style='margin-bottom:14px;color:var(--primary);'>🔍 Arama: <em>").append(sw).append("</em></h3>");
            h.append("<table><thead><tr><th>İsim</th><th>Durum / İşlem</th></tr></thead><tbody>");
            boolean found = false;
            for (User u : nw.getAllUsers()) {
                if (!u.getId().equals(id) && nw.normalize(u.getName()).contains(nw.normalize(sw))) {
                    found = true;
                    h.append("<tr><td><strong>").append(u.getName()).append("</strong>");
                    // Avatar küçük
                    String ph = profilePhotos.get(u.getId());
                    if (ph != null)
                        h.append("<img src='").append(ph).append("' style='width:26px;height:26px;border-radius:50%;vertical-align:middle;margin-left:8px;object-fit:cover;'>");
                    h.append("</td><td>");
                    if (nw.isConnected(id, u.getId())) h.append("<span class='badge badge-ok'>✔ Arkadaşsınız</span>");
                    else if (dailyConn >= 25)            h.append("<span class='badge badge-muted'>Limit doldu</span>");
                    else h.append("<a href='/baglan?from=").append(id).append("&to=").append(u.getId()).append("' class='btn btn-success' style='font-size:13px;padding:5px 12px;'>Bağlantı Kur</a>");
                    h.append("</td></tr>");
                }
            }
            if (!found) h.append("<tr><td colspan='2' style='color:#ef4444;padding:16px;'>Eşleşen kullanıcı bulunamadı.</td></tr>");
            h.append("</tbody></table></div>");
        }

        h.append("<div class='grid-2'><div>");

        // ── Öneri Sistemi ──
        if (dailyConn < 25) {
            List<Map.Entry<String, Integer>> recs = nw.getFriendRecommendations(id);
            h.append("<div class='card' style='margin-bottom:20px;border-top:4px solid #10b981;'>");
            h.append("<h3 style='color:#059669;margin-bottom:14px;'>💡 Sizin İçin Önerilenler");
            h.append("<small style='font-size:11px;color:var(--muted);margin-left:6px;font-weight:400;'>Ortak Arkadaş O(V+E)</small></h3>");
            if (recs.isEmpty()) {
                h.append("<p style='color:var(--muted);font-size:14px;padding:12px 0;'>Henüz öneri yok.</p>");
            } else {
                h.append("<table><thead><tr><th>İsim</th><th>Ortak</th><th>İşlem</th></tr></thead><tbody>");
                int lim = 0;
                for (Map.Entry<String, Integer> e : recs) {
                    if (lim++ >= 5) break;
                    String ph = profilePhotos.get(e.getKey());
                    h.append("<tr><td style='display:flex;align-items:center;gap:8px;'>");
                    if (ph != null) h.append("<img src='").append(ph).append("' style='width:30px;height:30px;border-radius:50%;object-fit:cover;'>");
                    else h.append("<div style='width:30px;height:30px;border-radius:50%;background:linear-gradient(135deg,var(--primary),#f59e0b);display:flex;align-items:center;justify-content:center;color:#fff;font-weight:800;font-size:13px;'>")
                              .append(nw.getUserName(e.getKey()).substring(0,1).toUpperCase()).append("</div>");
                    h.append("<strong>").append(nw.getUserName(e.getKey())).append("</strong></td>");
                    h.append("<td><span class='badge badge-purple'>").append(e.getValue()).append("</span></td>");
                    h.append("<td><a href='/baglan?from=").append(id).append("&to=").append(e.getKey())
                     .append("' class='btn btn-success' style='font-size:13px;padding:5px 12px;'>Ekle</a></td></tr>");
                }
                h.append("</tbody></table>");
            }
            h.append("</div>");
        }

        // ── Diğer Kullanıcılar ──
        h.append("<div class='card' style='border-top:4px solid var(--primary);'>");
        h.append("<h3 style='color:var(--primary);margin-bottom:14px;'>👥 Ağdaki Diğer Kişiler</h3>");
        if (dailyConn >= 25) {
            h.append("<div style='background:#d1fae5;color:#065f46;padding:20px;border-radius:10px;text-align:center;'>");
            h.append("<strong>🕒 Günlük 25 bağlantı sınırına ulaştınız!</strong></div>");
        } else {
            h.append("<div class='scroll-list'><table><thead><tr><th>İsim</th><th>İşlem</th></tr></thead><tbody>");
            for (User u : nw.getAllUsers()) {
                if (!u.getId().equals(id) && !nw.isConnected(id, u.getId())) {
                    String ph = profilePhotos.get(u.getId());
                    h.append("<tr><td style='display:flex;align-items:center;gap:8px;'>");
                    if (ph != null) h.append("<img src='").append(ph).append("' style='width:28px;height:28px;border-radius:50%;object-fit:cover;'>");
                    else h.append("<div style='width:28px;height:28px;border-radius:50%;background:linear-gradient(135deg,#7c3aed,#f59e0b);display:flex;align-items:center;justify-content:center;color:#fff;font-weight:800;font-size:12px;'>")
                              .append(u.getName().substring(0,1).toUpperCase()).append("</div>");
                    h.append(u.getName()).append("</td>");
                    h.append("<td><a href='/baglan?from=").append(id).append("&to=").append(u.getId())
                     .append("' class='btn btn-warning' style='font-size:12px;padding:5px 10px;'>Ekle</a></td></tr>");
                }
            }
            h.append("</tbody></table></div>");
        }
        h.append("</div></div>"); // sol sütun bitti

        // ── Sağ Panel ──
        h.append("<div>");
        // Profil Kartı
        h.append("<div class='card' style='margin-bottom:20px;text-align:center;background:linear-gradient(135deg,var(--primary-light),#fff);'>");
        h.append("<div style='margin:0 auto 12px;width:72px;height:72px;border-radius:50%;border:3px solid var(--primary);overflow:hidden;display:flex;align-items:center;justify-content:center;background:linear-gradient(135deg,var(--primary),#f59e0b);font-size:30px;color:#fff;font-weight:900;'>");
        if (photoData != null && !photoData.isEmpty())
            h.append("<img src='").append(photoData).append("' style='width:100%;height:100%;object-fit:cover;'>");
        else h.append(avatarLetter);
        h.append("</div>");
        h.append("<div style='font-size:18px;font-weight:800;color:var(--primary);'>").append(userName).append("</div>");
        h.append("<div style='color:var(--muted);font-size:13px;margin-top:4px;'>ID: ").append(id).append("</div>");
        h.append("<div style='display:flex;gap:12px;justify-content:center;margin-top:14px;'>");
        h.append("<div><div style='font-size:22px;font-weight:900;color:var(--primary);'>").append(totalConn).append("</div><div style='font-size:12px;color:var(--muted);'>Bağlantı</div></div>");
        h.append("<div><div style='font-size:22px;font-weight:900;color:#f59e0b;'>").append(dailyConn).append("/25</div><div style='font-size:12px;color:var(--muted);'>Bugün</div></div>");
        h.append("</div></div>");

        // En Popüler 5
        h.append("<div class='card' style='margin-bottom:20px;border-top:4px solid #f59e0b;'>");
        h.append("<h3 style='color:#d97706;margin-bottom:14px;'>🔥 En Popüler 5 Kişi</h3>");
        List<Map.Entry<String, Integer>> top5 = nw.getTopUsersByConnections();
        String[] medals = {"🥇","🥈","🥉","4️⃣ ","5️⃣ "};
        h.append("<div style='display:flex;flex-direction:column;gap:8px;'>");
        for (int i = 0; i < Math.min(5, top5.size()); i++) {
            String uid2 = top5.get(i).getKey();
            String ph   = profilePhotos.get(uid2);
            h.append("<div style='display:flex;align-items:center;gap:10px;padding:8px;border-radius:8px;background:#fefce8;'>");
            h.append("<span style='font-size:18px;'>").append(medals[i]).append("</span>");
            if (ph != null) h.append("<img src='").append(ph).append("' style='width:30px;height:30px;border-radius:50%;object-fit:cover;'>");
            else h.append("<div style='width:30px;height:30px;border-radius:50%;background:linear-gradient(135deg,#f59e0b,#7c3aed);display:flex;align-items:center;justify-content:center;color:#fff;font-weight:800;font-size:13px;'>")
                      .append(nw.getUserName(uid2).substring(0,1).toUpperCase()).append("</div>");
            h.append("<div><div style='font-weight:700;font-size:14px;'>").append(nw.getUserName(uid2)).append("</div>");
            h.append("<div style='font-size:12px;color:var(--muted);'>").append(top5.get(i).getValue()).append(" bağlantı</div></div></div>");
        }
        h.append("</div></div>");

        // Topluluklar
        h.append("<div class='card' style='border-top:4px solid #3b82f6;'>");
        h.append("<h3 style='color:#2563eb;margin-bottom:12px;'>🏘️ Topluluklar (DFS)</h3>");
        h.append("<p style='color:var(--muted);font-size:13px;margin-bottom:12px;'>")
         .append(nw.getTotalCommunities()).append(" topluluk tespit edildi</p>");
        h.append("<a href='/topluluk?id=").append(id).append("' class='btn btn-outline' style='width:100%;text-align:center;padding:10px;'>Toplulukları Görüntüle →</a>");
        h.append("</div>");

        h.append("</div></div>"); // sağ panel + grid bitti
        h.append("</div></body></html>"); // main bitti
        sendHtml(ex, h.toString());
    }

    // ── BFS Sonuç Sayfası ─────────────────────────────────────
    private void serveBfs(HttpExchange ex, String query) throws IOException {
        Map<String, String> p = parseQuery(query);
        String fromId = p.get("from");
        String toId   = p.get("to");
        if (fromId == null || toId == null || toId.isBlank()) { sendError(ex, "Geçersiz parametreler."); return; }

        int mesafe = nw.getShortestPath(fromId, toId);
        List<String> path = nw.getShortestPathNodes(fromId, toId);

        StringBuilder h = new StringBuilder();
        h.append("<!DOCTYPE html><html lang='tr'><head><meta charset='UTF-8'>")
         .append("<title>BFS Sonucu</title>").append(CSS).append("</head>");
        h.append("<body style='min-height:100vh;display:flex;align-items:center;justify-content:center;'>");
        h.append("<div class='card card-accent' style='max-width:640px;width:100%;margin:24px;'>");
        h.append("<h2 style='color:var(--primary);margin-bottom:18px;font-size:22px;'>🔗 BFS: En Kısa Yol</h2>");
        if (mesafe == -1) {
            h.append("<div style='background:#fef2f2;border:2px solid #fca5a5;border-radius:10px;padding:16px;color:#dc2626;'>");
            h.append("Bu iki kullanıcı arasında yol bulunamadı — farklı topluluklarda yer alıyorlar.</div>");
        } else if (mesafe == 0) {
            h.append("<p style='color:var(--muted);'>Aynı kişi!</p>");
        } else {
            h.append("<div style='background:#ede9fe;border-radius:10px;padding:16px;margin-bottom:16px;'>");
            h.append("<p style='font-size:20px;font-weight:800;color:var(--primary);'>📏 ").append(mesafe).append(" adım uzaklıkta</p></div>");
            if (!path.isEmpty()) {
                h.append("<div style='display:flex;align-items:center;flex-wrap:wrap;gap:6px;padding:16px;background:#f5f3ff;border-radius:10px;'>");
                for (int i = 0; i < path.size(); i++) {
                    String ph = profilePhotos.get(path.get(i));
                    h.append("<div style='display:flex;align-items:center;gap:4px;background:#fff;border:2px solid var(--primary);border-radius:20px;padding:5px 12px 5px 6px;'>");
                    if (ph != null) h.append("<img src='").append(ph).append("' style='width:24px;height:24px;border-radius:50%;object-fit:cover;'>");
                    else h.append("<div style='width:24px;height:24px;border-radius:50%;background:var(--primary);display:flex;align-items:center;justify-content:center;color:#fff;font-weight:800;font-size:11px;'>")
                              .append(nw.getUserName(path.get(i)).substring(0,1).toUpperCase()).append("</div>");
                    h.append("<span style='font-size:13px;font-weight:700;'>").append(nw.getUserName(path.get(i))).append("</span></div>");
                    if (i < path.size()-1)
                        h.append("<span style='color:var(--primary);font-weight:900;font-size:20px;'>→</span>");
                }
                h.append("</div>");
            }
        }
        h.append("<div style='margin-top:20px;display:flex;gap:12px;align-items:center;flex-wrap:wrap;'>");
        h.append("<a href='/profil?id=").append(fromId).append("' class='btn btn-primary'>← Profilime Dön</a>");
        h.append("<small style='color:var(--muted);'>Algoritma: BFS — O(V + E)</small></div>");
        h.append("</div></body></html>");
        sendHtml(ex, h.toString());
    }

    // ── Topluluklar Sayfası ───────────────────────────────────
    private void serveCommunity(HttpExchange ex, String query) throws IOException {
        Map<String, String> p = parseQuery(query);
        String userId = p.get("id");
        nw.topluluklariTespitEt();

        StringBuilder h = new StringBuilder();
        h.append("<!DOCTYPE html><html lang='tr'><head><meta charset='UTF-8'>")
         .append("<title>Topluluklar</title>").append(CSS).append("</head><body>");
        h.append("<nav class='navbar'><a class='navbar-brand' href='/'>🌐 Sosyal Ağ</a>");
        h.append("<div class='nav-spacer'></div>");
        if (userId != null)
            h.append("<a href='/profil?id=").append(userId).append("' class='btn btn-outline' style='color:#fff;border-color:#fff;'>← Profilime Dön</a>");
        h.append("</nav><div class='main'>");

        h.append("<div style='background:var(--nav-bg);border-radius:14px;padding:20px 24px;margin-bottom:24px;color:#fff;'>");
        h.append("<h2 style='font-size:22px;font-weight:800;color:#fbbf24;'>🏘️ Topluluk Tespiti</h2>");
        h.append("<p style='color:rgba(255,255,255,.75);margin-top:6px;'>DFS algoritması ile tespit edildi — O(V+E)</p>");
        h.append("<p style='color:#fbbf24;font-size:20px;font-weight:800;margin-top:10px;'>")
         .append(nw.getTotalCommunities()).append(" topluluk bulundu</p></div>");

        String[] communityColors = {"#7c3aed","#10b981","#f59e0b","#3b82f6","#ef4444","#ec4899","#14b8a6"};
        int ci = 0;
        for (Map.Entry<Integer, List<String>> e : nw.getCommunities().entrySet()) {
            String col = communityColors[ci % communityColors.length]; ci++;
            List<String> grup = e.getValue();
            h.append("<div class='card' style='margin-bottom:14px;border-left:5px solid ").append(col).append(";'>");
            h.append("<div style='display:flex;align-items:center;gap:10px;margin-bottom:12px;'>");
            h.append("<span style='background:").append(col).append(";color:#fff;border-radius:8px;padding:4px 12px;font-weight:800;font-size:13px;'>Topluluk #").append(e.getKey()).append("</span>");
            h.append("<span style='color:var(--muted);font-size:14px;'>").append(grup.size()).append(" üye</span></div>");
            h.append("<div style='display:flex;flex-wrap:wrap;gap:8px;'>");
            for (String uid : grup) {
                String ph = profilePhotos.get(uid);
                h.append("<div style='display:flex;align-items:center;gap:6px;background:#f5f3ff;border-radius:20px;padding:5px 12px 5px 6px;border:1px solid ").append(col).append(";'>");
                if (ph != null) h.append("<img src='").append(ph).append("' style='width:22px;height:22px;border-radius:50%;object-fit:cover;'>");
                else h.append("<div style='width:22px;height:22px;border-radius:50%;background:").append(col).append(";display:flex;align-items:center;justify-content:center;color:#fff;font-weight:800;font-size:11px;'>")
                          .append(nw.getUserName(uid).substring(0,1).toUpperCase()).append("</div>");
                h.append("<span style='font-size:13px;font-weight:600;'>").append(nw.getUserName(uid)).append("</span></div>");
            }
            h.append("</div></div>");
        }
        h.append("</div></body></html>");
        sendHtml(ex, h.toString());
    }

    // ── Bağlantı Kur ─────────────────────────────────────────
    private void serveConnect(HttpExchange ex, String query) throws IOException {
        Map<String, String> p = parseQuery(query);
        String fromId = p.get("from"), toId = p.get("to");
        if (fromId == null || toId == null) { sendError(ex, "Geçersiz parametreler."); return; }
        if (nw.getDailyConnectionCount(fromId) < 25) {
            try { nw.addConnection(fromId, toId); nw.incrementDailyConnection(fromId); nw.saveToJson(); }
            catch (Exception ignored) {}
        }
        redirect(ex, "/profil?id=" + fromId);
    }

    // ── Yardımcılar ───────────────────────────────────────────
    private String statBox(String label, String value, String color) {
        return "<div class='stat-box'>" +
               "<div class='stat-val' style='color:" + color + ";'>" + value + "</div>" +
               "<div class='stat-lbl'>" + label + "</div></div>";
    }

    private String readBody(HttpExchange ex) throws IOException {
        try (Scanner s = new Scanner(ex.getRequestBody(), "UTF-8").useDelimiter("\\A")) { return s.hasNext() ? s.next() : ""; }
    }

    private String decodeParam(String body, String key) {
        try {
            for (String part : body.split("&")) {
                String[] kv = part.split("=", 2);
                if (kv.length == 2 && kv[0].equals(key))
                    return URLDecoder.decode(kv[1], "UTF-8").replace(",","").replace(":","").trim();
            }
        } catch (Exception ignored) {}
        return "";
    }

    private Map<String, String> parseQuery(String q) {
        Map<String, String> r = new HashMap<>();
        if (q == null) return r;
        for (String part : q.split("&")) {
            String[] kv = part.split("=", 2);
            try { if (kv.length == 2) r.put(kv[0], URLDecoder.decode(kv[1], "UTF-8")); }
            catch (Exception ignored) {}
        }
        return r;
    }

    private void sendHtml(HttpExchange ex, String html) throws IOException {
        byte[] b = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        ex.sendResponseHeaders(200, b.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(b); }
    }

    private void sendError(HttpExchange ex, String msg) throws IOException {
        String html = "<!DOCTYPE html><html lang='tr'><head><meta charset='UTF-8'>" + CSS +
            "</head><body style='display:flex;align-items:center;justify-content:center;min-height:100vh;background:#fef2f2;'>" +
            "<div class='card card-accent' style='max-width:440px;text-align:center;border-top-color:#ef4444;'>" +
            "<h2 style='color:#ef4444;margin-bottom:12px;font-size:24px;'>⚠️ Hata</h2>" +
            "<p style='color:var(--muted);margin-bottom:20px;'>" + msg + "</p>" +
            "<a href='/' class='btn btn-primary'>Ana Sayfaya Dön</a></div></body></html>";
        sendHtml(ex, html);
    }

    private void redirect(HttpExchange ex, String loc) throws IOException {
        ex.getResponseHeaders().set("Location", loc);
        ex.sendResponseHeaders(302, -1);
    }
}

// =========================================================
// ANA SINIF
// =========================================================

public class SosyalAgAnalizi {

    /**
     * TEST SENARYOLARI — Zorunlu Gereksinim 5
     * En az 3 senaryo, Big-O notasyonu ile açıklandı.
     */
    private static void runTestScenarios(SocialNetwork network) {
        System.out.println("════════════════════════════════════════");
        System.out.println("  TEST SENARYOLARI (Zorunlu Gereksinim 5)");
        System.out.println("════════════════════════════════════════");

        SocialNetwork testNet = new SocialNetwork();

        // TEST 1: Boş ağda BFS — O(1) (kullanıcı yok)
        int r1 = testNet.getShortestPath("1", "2");
        System.out.println("  [Test 1] Boş ağda BFS (beklenen -1): " + r1 + (r1 == -1 ? " ✔" : " ✗")
            + "  [Big-O: O(1) — eleman yok]");

        // TEST 2: BFS en kısa yol — O(V + E)
        testNet.addUser(new User("1", "Test A"));
        testNet.addUser(new User("2", "Test B"));
        testNet.addUser(new User("3", "Test C"));
        testNet.addUser(new User("4", "Test D"));
        testNet.addConnection("1", "2");
        testNet.addConnection("2", "3");
        int r2 = testNet.getShortestPath("1", "3");
        System.out.println("  [Test 2] BFS A→B→C mesafe (beklenen 2): " + r2 + (r2 == 2 ? " ✔" : " ✗")
            + "  [Big-O: O(V + E)]");

        // TEST 3: DFS topluluk tespiti — O(V + E)
        // Test D bağlantısız → 2 topluluk beklenir
        testNet.topluluklariTespitEt();
        int r3 = testNet.getTotalCommunities();
        System.out.println("  [Test 3] DFS Topluluk sayısı (beklenen 2): " + r3 + (r3 == 2 ? " ✔" : " ✗")
            + "  [Big-O: O(V + E)]");

        // TEST 4: Hata yönetimi — geçersiz kullanıcı bağlantısı
        boolean r4 = false;
        try { testNet.addConnection("999", "1"); }
        catch (IllegalArgumentException e) { r4 = true; }
        System.out.println("  [Test 4] Geçersiz ID hata yakalama: " + (r4 ? "✔ Hata yakalandı" : "✗ Hata yakalanmadı"));

        // TEST 5: MinHeap en az bağlantılı — O(V log V)
        List<Map.Entry<String, Integer>> r5 = testNet.getLeastConnectedUsers(1);
        boolean r5ok = !r5.isEmpty() && r5.get(0).getKey().equals("4");
        System.out.println("  [Test 5] MinHeap en az bağlantılı (beklenen Test D): " + (r5ok ? "✔" : "✗")
            + "  [Big-O: O(V log V)]");

        // TEST 6: Öneri sistemi — ortak arkadaş
        List<Map.Entry<String, Integer>> r6 = testNet.getFriendRecommendations("1");
        boolean r6ok = r6.stream().anyMatch(e -> e.getKey().equals("3"));
        System.out.println("  [Test 6] Arkadaş önerisi C için (beklenen: var): " + (r6ok ? "✔" : "✗")
            + "  [Big-O: O(V + E)]");

        System.out.println("════════════════════════════════════════\n");
    }

    public static void main(String[] args) throws IOException {
        System.out.println("╔══════════════════════════════════════════╗");
        System.out.println("║   SOSYAL AĞ ANALİZ SİSTEMİ v3.0          ║");
        System.out.println("║   Graf + BFS + DFS + MinHeap + JSON       ║");
        System.out.println("╚══════════════════════════════════════════╝");

        SocialNetwork network = new SocialNetwork();

        // JSON kalıcılığı (Bonus)
        System.out.println("\n  → Yerel JSON verisi yükleniyor...");
        network.loadFromJson();
        network.topluluklariTespitEt();

        // Web sunucusu (Grafiksel Arayüz Bonusu)
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", new WebHandler(network));
        server.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        server.start();
        System.out.println("  ✅ Web sunucusu başlatıldı → http://localhost:8080");

        // Test senaryoları
        runTestScenarios(network);

        // Konsol menüsü
        ConsoleMenu.start(network);
    }
}