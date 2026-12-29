(ns climate-changing.frontend.charts-test
  (:require [climate-changing.frontend.charts :as charts]
            [clojure.test :refer [deftest is testing]]))

(defn- rendered-texts
  "All string leaves of a hiccup tree, in document order."
  [hiccup]
  (filter string? (flatten hiccup)))

;; Bins: cold (max <= 0), neither, hot (min >= 30).
(def ^:private bins
  [{:min -5 :max 0} {:min 0 :max 30} {:min 30 :max 35}])

(def ^:private typical-summary
  {:bins    bins
   :periods [{:start "1940-01-01T00:00:00Z" :counts [900 90 10]}
             {:start "1950-01-01T00:00:00Z" :counts [900 90 10]}
             {:start "2000-01-01T00:00:00Z" :counts [800 180 20]}
             {:start "2010-01-01T00:00:00Z" :counts [800 180 20]}]})

(def ^:private typical-means
  {:periods [{:start "1940-01-01T00:00:00Z" :mean 10.0 :n 1000}
             {:start "1950-01-01T00:00:00Z" :mean 10.0 :n 1000}
             {:start "2000-01-01T00:00:00Z" :mean 12.5 :n 1000}
             {:start "2010-01-01T00:00:00Z" :mean 12.5 :n 1000}]})

(deftest summary-facts-hours-per-year-test
  (testing "hot/cold frequencies are shown as expected hours per year"
    (let [texts (set (rendered-texts (charts/summary-facts typical-summary
                                                           typical-means :c)))]
      ;; 20/2000 and 40/2000 of 8766 hrs; 1800/2000 and 1600/2000 of 8766 hrs.
      (is (contains? texts " (88 hrs/yr → 175 hrs/yr)"))
      (is (contains? texts " (7889 hrs/yr → 7013 hrs/yr)"))
      (is (contains? texts "2.0× more"))
      (is (contains? texts "1.1× fewer"))
      (is (contains? texts "+2.5°C"))
      (is (contains? texts " (10.0 °C → 12.5 °C)"))))
  (testing "temperature readouts follow the display unit"
    (let [texts (set (rendered-texts (charts/summary-facts typical-summary
                                                           typical-means :f)))]
      (is (contains? texts " (50.0 °F → 54.5 °F)"))
      (is (contains? texts "Hot hours (≥86 °F): ")))))

(def ^:private edge-summary
  ;; 10000 observations per period. Baseline: 1 cold hour and no hot hours
  ;; in total; modern: 200 cold hours and 3 hot hours in total.
  {:bins    bins
   :periods [{:start "1940-01-01T00:00:00Z" :counts [1 9999 0]}
             {:start "1950-01-01T00:00:00Z" :counts [0 10000 0]}
             {:start "2000-01-01T00:00:00Z" :counts [100 9900 0]}
             {:start "2010-01-01T00:00:00Z" :counts [100 9897 3]}]})

(deftest summary-facts-edge-hours-per-year-test
  (testing "zero, sub-hour, and singular rates stay distinct"
    (let [texts (set (rendered-texts (charts/summary-facts edge-summary
                                                           typical-means :c)))]
      ;; 1/20000 of 8766 hrs is < 1; 3/20000 rounds to 1 (singular).
      (is (contains? texts " (<1 hr/yr → 88 hrs/yr)"))
      (is (contains? texts " (0 hrs/yr → 1 hr/yr)"))
      (is (contains? texts "new (none in baseline)")))))

(deftest summary-facts-guards-test
  (is (nil? (charts/summary-facts {} {} :c)))
  (is (nil? (charts/summary-facts {:bins bins :periods []} typical-means :c)))
  (testing "no baseline or modern period yields no facts"
    (is (nil? (charts/summary-facts
               {:bins    bins
                :periods [{:start "1960-01-01T00:00:00Z" :counts [1 1 1]}]}
               typical-means :c)))))
