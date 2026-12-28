(ns archive.scala-types-test
  (:require
   [archive.scala :as scala]
   [clojure.test :refer [deftest is testing]]
   [erv.types :as types]
   [malli.core :as m]))

(defn- valid?
  [schema value]
  (is (m/validate schema value)
      (pr-str (m/explain schema value))))

(def ^:private sample-scl
  "! sample.scl
!
Sample scale
 2
!
 3/2
 2/1")

(deftest archive-scale-data-types-test
  (testing "get-scale note shape"
    (let [scale (scala/get-scale sample-scl)]
      (is (seq scale))
      (valid? types/Note (first scale))))
  (testing "parse-file scale data"
    (valid? types/ScaleData (scala/parse-file sample-scl)))
  (testing "parse-files scale data"
    (with-redefs [scala/get-scl-files (constantly [sample-scl])]
      (let [scales (scala/parse-files)]
        (is (= 1 (count scales)))
        (valid? types/ScaleData (first scales))))))
