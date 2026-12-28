(ns archive.datasets
  "Bundled scale archive definitions."
  (:require [archive.core :as core]))

(def scala-archive
  {:name "scala-archive"
   :scale :scala-archive
   :source "https://huygens-fokker.org/docs/scales.zip"
   :zip "resources/scales.zip"})

(def semantic-danielou-53
  {:name "semantic-danielou-53"
   :scale :semantic-danielou-53
   :source "https://www.semantic-danielou.com/semantic-danielou-53/download-and-installation-semantic-danielou-53/"
   :zip "resources/SD-53_v.2_scala_files (1).zip"})

(def narenratan-scale-library
  {:name "narenratan-scale-library"
   :scale :narenratan-scale-library
   :source "https://github.com/narenratan/scale-library"
   :dir "resources/narenratan-scale-library/scales"})

(def all
  [scala-archive semantic-danielou-53 narenratan-scale-library])

(defn generate!
  ([dataset]
   (core/write-dataset! dataset))
  ([dataset options]
   (core/write-dataset! dataset options)))

(defn generate-all!
  ([]
   (mapv generate! all))
  ([options]
   (mapv #(generate! % options) all)))

(defn generate-data-set!
  ([dataset]
   (core/write-data-set! dataset (core/parse-files dataset)))
  ([dataset output-dir]
   (core/write-data-set! dataset (core/parse-files dataset) output-dir)))

(defn generate-data-sets!
  ([]
   (mapv generate-data-set! all))
  ([output-dir]
   (mapv #(generate-data-set! % output-dir) all)))
