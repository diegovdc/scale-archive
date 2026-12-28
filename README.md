# scale-archive

JVM-only Clojure tooling and data for third-party scale archives.

## Archive tooling

`archive.core` provides the generic JVM-only parsing and generation code.
`archive.datasets` defines the bundled archives:

- `scala-archive`
- `semantic-danielou-53`
- `narenratan-scale-library`

`archive.scala` remains the Scala-specific entry point.

For each archive, generation writes:

- `src/archive/<archive-name>.edn` and
  `src/archive/<archive-name>.json` — the full parsed archive.
- `resources/data-sets/<archive-name>-directory.edn` — the directory/reference
  listing.
- `resources/data-sets/<archive-name>/<id>.edn` — one EDN file per scale.

Archives are generated from source zips placed in `resources/`. The source
zips are not tracked by Git; download them from the URLs below to regenerate
the datasets. SCL files that cannot be parsed are skipped with a warning
instead of aborting the whole archive.

```clojure
(require '[archive.datasets :as datasets])
(datasets/generate-all!)
```

This project is Clojure/JVM only and depends on
[`erv`](https://github.com/diegovdc/erv) for scale parsing.

## Using from another project

This project can be consumed as a normal `deps.edn` dependency. It is
JVM-only, so it can be required from Clojure tooling but not from
ClojureScript browser code. For example, a consuming `deps.edn` can use a
local checkout:

```clojure
{:deps {io.github.diegovdc/scale-archive
        {:local/root "../scale-archive"}}}
```

or a Git dependency with `:git/url` and `:git/sha`.

The generation functions accept output arguments:

```clojure
(require '[archive.datasets :as datasets])

;; Write the directory and per-scale EDN files for one archive.
(datasets/generate-data-set! datasets/scala-archive
                             "path/to/archives")

;; Write the directory and per-scale EDN files for every archive.
(datasets/generate-data-sets! "path/to/archives")

;; Write everything, choosing both the full-archive and data-set directories.
(datasets/generate! datasets/scala-archive
                    {:archive-dir "path/to/archive-files"
                     :output-dir "path/to/archives"})
```

`generate-data-set!` writes `<output-dir>/<archive-name>-directory.edn` and
`<output-dir>/<archive-name>/<id>.edn`. `generate!` additionally writes
`<archive-dir>/<archive-name>.edn` and `<archive-dir>/<archive-name>.json`.
The default values are `resources/data-sets` for `:output-dir` and
`src/archive` for `:archive-dir`. Output paths are used as given, relative to
the current working directory. Bundled input archive paths are resolved
relative to this project, so generation works when this project is consumed
as a dependency from another directory.

## Resources

- `resources/data-sets/` — generated directory and per-scale EDN files.
- `resources/narenratan-scale-library/` — git submodule for
  https://github.com/narenratan/scale-library. Only the scale data in its
  `scales/` directory may be used; none of its code should be used.

  Clone with `git clone --recurse-submodules`, or initialize an existing checkout
  with `git submodule update --init`. Update the resource with:

  ```sh
  git submodule update --remote resources/narenratan-scale-library
  ```

Source zips are not committed and are ignored by Git. To regenerate the
datasets, place them in `resources/`:

- `resources/scales.zip` — Scala scale archive, from
  https://huygens-fokker.org/docs/scales.zip
- `resources/SD-53_v.2_scala_files (1).zip` — Semantic Danielou 53 scale
  files, from
  https://www.semantic-danielou.com/semantic-danielou-53/download-and-installation-semantic-danielou-53/

## Tests

```sh
clojure -M:test
```
