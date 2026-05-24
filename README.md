# 🌐 Sosyal Ağ Analiz Sistemi (v3.0)

Bu proje, **Tekirdağ Namık Kemal Üniversitesi Bilgisayar Mühendisliği Bölümü** Veri Yapıları dersi dönem sonu ödevi kapsamında geliştirilmiştir. Proje, kullanıcılar arasındaki ilişkileri bir **Yönlü Olmayan Graf (Undirected Graph)** olarak modeller; Genişlik Öncelikli Arama (BFS), Derinlik Öncelikli Arama (DFS) ve Öncelikli Kuyruk (Min-Heap) mimarileriyle gelişmiş ağ analizleri gerçekleştirir.

---

## 👥 Hazırlayanlar
* **Samet Dönmez**
* **Esma Nur Demirer**

---

## 🚀 Proje Özellikleri ve Uygulanan Yapılar

1. **Sıfırdan Geliştirilen Çekirdek Veri Yapıları (Kütüphanesiz):**
   * `CustomQueue`: BFS algoritmasının katman dolaşımında (level-order) kullanılan, bağlı liste (linked-list) tabanlı FIFO kuyruk mimarisi.
   * `MinHeap`: Ağdaki en az bağlantılı kişileri logaritmik zamanda O(log n) sıralayıp çekmek için sıfırdan yazılmış dizi tabanlı İkili Minimum Yığıt yapısı.
2. **Graf Yapısı ve Komşuluk Listesi:** Bellek optimizasyonu amacıyla seyrek graf (sparse graph) felsefesine uygun olarak `HashMap<String, List<String>>` yapısında kurulmuştur. Bellek alanı O(V + E) seviyesindedir.
3. **Gelişmiş Analiz Algoritmaları:**
   * **BFS (Breadth-First Search):** İki kullanıcı arasındaki en kısa el sıkışma mesafesini ve geçiş adımlarını hesaplar.
   * **DFS (Depth-First Search):** Ağdaki izole alt grafları (bağımsız topluluk adalarını) bağlı bileşenler (connected components) algoritmasıyla tespit eder.
4. **Yerel JSON Kalıcılık Yönetimi (Bonus):** Herhangi bir dış kütüphane (GSON, Jackson vb.) kullanılmadan, tamamen string manipülasyonu ve özel blok ayıklama mantığıyla yazılmış yerel JSON okuma/yazma sistemi (`JsonPersistence`).
5. **Grafiksel Kullanıcı Arayüzü (Web Dashboard Bonus):** Java'nın dahili `HttpServer` modülü kullanılarak `8080` portu üzerinden hizmet veren, dinamik veri senkronizasyonlu web arayüzü.

---

## 🛠️ Kurulum ve Çalıştırma Talimatları

### Ön Gereksinimler
* Bilgisayarınızda **JDK 11** veya üzeri bir Java SE geliştirme kitinin yüklü ve ortam değişkenlerine (`PATH`) ekli olması gerekmektedir.

### Adım 1: Kaynak Kod Dosyasını Hazırlama
Kod klasörünüzün içinde ana kaynak kod dosyasının adının tam olarak **`SosyalAgAnalizi.java`** olduğundan emin olun (Büyük-küçük harflere ve parantez/boşluk olmamasına dikkat edin).

### Adım 2: Bytecode Derleme (Compile)
Terminali (CMD, PowerShell veya VS Code Terminali) kaynak kodun bulunduğu klasör dizininde açın ve şu komutu yazarak Java kodunu derleyin:
```bash
javac SosyalAgAnalizi.java

## 📊 Sistem Mimarisi & UML Diyagramı

Projenin Nesne Yönelimli Analiz ve Tasarım (OOAD) prensiplerine uygun olarak hazırlanan UML sınıf diyagramı aşağıda yer almaktadır:

![UML Diyagramı](Rapor/UML_Diyagrami.png)
