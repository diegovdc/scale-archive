(ns archive.core
  "Generic JVM-only tooling for scale archives."
  (:require [clojure.data.json :as json]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [erv.scale.scl :as scl])
  (:import
   [java.nio.charset StandardCharsets]
   [java.security MessageDigest]
   [java.util.zip ZipFile]))

(defn- bytes->hex [^bytes bs]
  (let [sb (StringBuilder.)]
    (doseq [b bs]
      (.append sb (format "%02x" (bit-and b 0xff))))
    (.toString sb)))

(defn sha-256 [^String s]
  (let [md (MessageDigest/getInstance "SHA-256")]
    (bytes->hex (.digest md (.getBytes s StandardCharsets/UTF_8)))))

(defn keyword->camel [kw]
  (let [[head & rest*] (-> (name kw)
                           (str/split #"-"))]
    (apply str head (map str/capitalize rest*))))

(def ^:private project-root
  (some-> (io/resource "archive/datasets.clj")
          io/file
          .getParentFile
          .getParentFile
          .getParentFile))

(defn input-file
  "Resolve an archive input path relative to this project when it is not
  absolute. This keeps bundled inputs working when the project is consumed
  as a dependency from another working directory."
  [path]
  (let [file (io/file path)]
    (if (.isAbsolute file)
      file
      (io/file (or project-root (io/file ".")) path))))

(defn zip-scl-files [path]
  (with-open [zip (ZipFile. (input-file path))]
    (->> (enumeration-seq (.entries zip))
         (remove #(.isDirectory ^java.util.zip.ZipEntry %))
         (map #(.getName ^java.util.zip.ZipEntry %))
         (filter #(str/ends-with? % ".scl"))
         (remove #(or (str/includes? % "__MACOSX")
                      (str/includes? % "/._")))
         (sort)
         (mapv (fn [entry-name]
                 (slurp (.getInputStream zip (.getEntry zip entry-name))))))))

(defn dir-scl-files [path]
  (->> (file-seq (input-file path))
       (filter #(.isFile ^java.io.File %))
       (filter #(str/ends-with? (.getName ^java.io.File %) ".scl"))
       (remove #(str/starts-with? (.getName ^java.io.File %) "._"))
       (sort-by #(.getPath ^java.io.File %))
       (mapv slurp)))

(defn get-scl-files
  [{:keys [zip dir] :as dataset}]
  (cond
    zip (zip-scl-files zip)
    dir (dir-scl-files dir)
    :else (throw (ex-info "Dataset requires :zip or :dir" {:dataset dataset}))))

(defn parse-file
  [dataset scl]
  (let [scale (scl/get-scale scl)]
    {:meta {:id (sha-256 scl)
            :scale (:scale dataset)
            :source (:source dataset)
            :size (count scale)
            :filename (scl/get-title scl)
            :description (scl/get-description scl)
            :content scl}
     :scale scale}))

(defn parse-files
  ([dataset]
   (parse-files dataset (get-scl-files dataset)))
  ([dataset scl-files]
   (->> scl-files
        (remove nil?)
        (keep (fn [scl]
                (try
                  (parse-file dataset scl)
                  (catch Exception e
                    (binding [*out* *err*]
                      (println "Skipping invalid SCL in" (:name dataset)
                               (str "(" (scl/get-title scl) "):")
                               (.getMessage e)))
                    (when-let [line (:line (ex-data e))]
                      (binding [*out* *err*]
                        (println "  " line)))
                    nil))))
        vec)))

(def default-archive-dir "src/archive")
(def default-output-dir "resources/data-sets")

(defn archive-edn-path
  ([dataset]
   (archive-edn-path dataset default-archive-dir))
  ([dataset archive-dir]
   (str (io/file archive-dir (str (:name dataset) ".edn")))))

(defn archive-json-path
  ([dataset]
   (archive-json-path dataset default-archive-dir))
  ([dataset archive-dir]
   (str (io/file archive-dir (str (:name dataset) ".json")))))

(defn directory-path
  ([dataset]
   (directory-path dataset default-output-dir))
  ([dataset output-dir]
   (str (io/file output-dir (str (:name dataset) "-directory.edn")))))

(defn scales-dir
  ([dataset]
   (scales-dir dataset default-output-dir))
  ([dataset output-dir]
   (str (io/file output-dir (:name dataset)))))

(defn write-archive-json
  ([dataset archive]
   (write-archive-json dataset archive (archive-json-path dataset)))
  ([_dataset archive path]
   (io/make-parents path)
   (spit path (json/write-str archive :key-fn keyword->camel))
   :done))

(defn write-archive-edn
  ([dataset archive]
   (write-archive-edn dataset archive (archive-edn-path dataset)))
  ([_dataset archive path]
   (io/make-parents path)
   (spit path (pr-str archive))
   :done))

(defn directory-entry
  [{:keys [meta scale]}]
  (let [rational-scale? (every? #(or (= 1 (:bounded-ratio %))
                                     (rational? (:bounded-ratio %)))
                                scale)]
    (-> meta
        (dissoc :source :content)
        (assoc :rational? rational-scale?))))

(defn directory-entries
  [archive]
  (->> archive
       (filter #(-> % :meta :filename))
       (mapv directory-entry)))

(defn write-directory-edn
  ([dataset archive]
   (write-directory-edn dataset archive (directory-path dataset)))
  ([_dataset archive path]
   (io/make-parents path)
   (spit path (pr-str (directory-entries archive)))
   :done))

(defn write-scale-edns
  ([dataset archive]
   (write-scale-edns dataset archive (scales-dir dataset)))
  ([_dataset archive dir]
   (doseq [{:keys [meta] :as data} (filter #(-> % :meta :filename) archive)]
     (let [filename (format "%s/%s.edn" dir (:id meta))]
       (io/make-parents filename)
       (spit filename (pr-str data))))
   :done))

(defn write-dataset!
  ([dataset]
   (write-dataset! dataset (parse-files dataset) {}))
  ([dataset archive]
   (write-dataset! dataset archive {}))
  ([dataset archive {:keys [archive-dir output-dir]
                     :or {archive-dir default-archive-dir
                          output-dir default-output-dir}}]
   (write-archive-edn dataset archive (archive-edn-path dataset archive-dir))
   (write-archive-json dataset archive (archive-json-path dataset archive-dir))
   (write-directory-edn dataset archive (directory-path dataset output-dir))
   (write-scale-edns dataset archive (scales-dir dataset output-dir))
   :done))

(defn write-data-set!
  ([dataset archive]
   (write-data-set! dataset archive default-output-dir))
  ([dataset archive output-dir]
   (write-directory-edn dataset archive (directory-path dataset output-dir))
   (write-scale-edns dataset archive (scales-dir dataset output-dir))
   :done))
