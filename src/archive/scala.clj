(ns archive.scala
  "Parse the Scala archive: https://huygens-fokker.org/docs/scalesdir.txt,
  https://huygens-fokker.org/scala/downloads.html, https://huygens-fokker.org/docs/scales.zip.
  JVM-only archive tooling."
  (:require [archive.core :as core]
            [archive.datasets :as datasets]
            [erv.scale.scl :as scl]))

(def dataset datasets/scala-archive)
(def source (:source dataset))

(defn get-scl-files []
  (core/get-scl-files dataset))

(defn get-title [scl]
  (scl/get-title scl))

(defn get-description [scl]
  (scl/get-description scl))

(defn parse-scale [scl]
  (scl/parse-scale scl))

(defn get-scale [scl]
  (scl/get-scale scl))

(def sha-256 core/sha-256)

(defn parse-file [scl]
  (core/parse-file dataset scl))

(def keyword->camel core/keyword->camel)

(defn parse-files []
  (core/parse-files dataset (get-scl-files)))

(defn write-archive-json [path]
  (core/write-archive-json dataset (parse-files) path))

(defn write-archive-edn [path]
  (core/write-archive-edn dataset (parse-files) path))
