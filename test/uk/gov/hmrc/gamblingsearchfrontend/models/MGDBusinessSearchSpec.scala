/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.gamblingsearchfrontend.models

import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.libs.json.Json

import java.time.LocalDate

class MGDBusinessSearchSpec extends AnyFreeSpec with Matchers {

  private val businessItem = MGDBusinessSearchItem(
    businessName = Some("Business business"),
    tradingName = Some("betting 22"),
    address = Some("Springfield Quay, Glasgow, G5 8NP")
  )

  private val businessItemJson = Json.obj(
    "businessName" -> "Business business",
    "tradingName"  -> "betting 22",
    "address"      -> "Springfield Quay, Glasgow, G5 8NP"
  )

  private val businessSearch = MGDBusinessSearch(
    items = Seq(businessItem),
    totalRows = BigDecimal(26),
    searchDate = Some(LocalDate.of(2026, 12, 9))
  )

  private val businessSearchJson = Json.obj(
    "items"      -> Json.arr(businessItemJson),
    "totalRows"  -> 26,
    "searchDate" -> "2026-12-09"
  )

  "MGDBusinessSearchItem" - {

    "must serialize MGDBusinessSearchItem to JSON" in { Json.toJson(businessItem) mustBe businessItemJson }
    "must deserialize JSON to MGDBusinessSearchItem" in {
      businessItemJson.as[MGDBusinessSearchItem] mustBe businessItem
    }

    "must deserialize JSON when tradingName is missing" in {
      val json = Json.obj("businessName" -> "Business business", "address" -> "Springfield Quay, Glasgow, G5 8NP")
      json.as[MGDBusinessSearchItem] mustBe businessItem.copy(tradingName = None)
    }

    "must deserialize JSON when businessName is missing" in {
      val json = Json.obj("tradingName" -> "betting 22", "address" -> "Springfield Quay, Glasgow, G5 8NP")
      json.as[MGDBusinessSearchItem] mustBe businessItem.copy(businessName = None)
    }

    "must deserialize JSON when address is missing" in {
      val json = Json.obj("businessName" -> "Business business", "tradingName" -> "betting 22")
      json.as[MGDBusinessSearchItem] mustBe businessItem.copy(address = None)
    }

    "must deserialize JSON when all fields are missing" in {
      Json.obj().as[MGDBusinessSearchItem] mustBe
        MGDBusinessSearchItem(None, None, None)
    }

    "must deserialize JSON when all fields are null" in {
      val json = Json.parse(
        """{
          |  "businessName": null,
          |  "tradingName": null,
          |  "address": null
          |}""".stripMargin
      )

      json.as[MGDBusinessSearchItem] mustBe
        MGDBusinessSearchItem(None, None, None)
    }

    "must serialize without optional fields when they are None" in {
      val item = MGDBusinessSearchItem(None, None, None)
      Json.toJson(item) mustBe Json.obj()
    }

    "must fail deserialization when businessName has an invalid type" in {
      val json =
        Json.obj("businessName" -> 123, "tradingName" -> "betting 22", "address" -> "Springfield Quay, Glasgow, G5 8NP")
      json.validate[MGDBusinessSearchItem].isError mustBe true
    }
  }

  "MGDBusinessSearch" - {

    "must serialize MGDBusinessSearch to JSON" in {
      Json.toJson(businessSearch) mustBe businessSearchJson
    }

    "must deserialize JSON to MGDBusinessSearch" in {
      businessSearchJson.as[MGDBusinessSearch] mustBe businessSearch
    }

    "must deserialize JSON when searchDate is missing" in {
      val json = Json.obj("items" -> Json.arr(businessItemJson), "totalRows" -> 26)
      json.as[MGDBusinessSearch] mustBe businessSearch.copy(searchDate = None)
    }

    "must deserialize JSON with empty items" in {
      val json = Json.obj("items" -> Json.arr(), "totalRows" -> 0, "searchDate" -> "2026-12-09")
      json.as[MGDBusinessSearch] mustBe MGDBusinessSearch(
        items = Seq.empty,
        totalRows = BigDecimal(0),
        searchDate = Some(LocalDate.of(2026, 12, 9))
      )
    }

    "must preserve totalRows independently of the number of items" in {
      val result = businessSearchJson.as[MGDBusinessSearch]

      result.items.size mustBe 1
      result.totalRows mustBe BigDecimal(26)
    }

    "must fail deserialization when totalRows is missing" in {
      val json = Json.obj("items" -> Json.arr(businessItemJson), "searchDate" -> "2026-12-09")
      json.validate[MGDBusinessSearch].isError mustBe true
    }

    "must fail deserialization when items is missing" in {
      val json = Json.obj("totalRows" -> 26, "searchDate" -> "2026-12-09")
      json.validate[MGDBusinessSearch].isError mustBe true
    }

    "must fail deserialization when searchDate is invalid" in {
      val json = Json.obj("items" -> Json.arr(businessItemJson), "totalRows" -> 26, "searchDate" -> "invalid-date")
      json.validate[MGDBusinessSearch].isError mustBe true
    }

    "must serialize without searchDate when it is None" in {
      val response = businessSearch.copy(searchDate = None)
      Json.toJson(response) mustBe Json.obj("items" -> Json.arr(businessItemJson), "totalRows" -> 26)
    }

    "must deserialize JSON when searchDate is null" in {
      val json =
        Json.obj("items" -> Json.arr(businessItemJson), "totalRows" -> 26, "searchDate" -> play.api.libs.json.JsNull)
      json.as[MGDBusinessSearch] mustBe businessSearch.copy(searchDate = None)
    }

    "must fail deserialization when totalRows has an invalid type" in {
      val json = Json.obj("items" -> Json.arr(businessItemJson), "totalRows" -> "invalid", "searchDate" -> "2026-12-09")
      json.validate[MGDBusinessSearch].isError mustBe true
    }
  }
}
