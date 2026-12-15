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

class PaginationParamsSpec extends AnyFreeSpec with Matchers {

  "PaginationParams" - {

    "when totalRecords is 0" - {
      val params = PaginationParams(totalRecords = 0, pageSize = 10, pageNo = 1)

      "must have totalPages, firstRecord and lastRecord of 0" in {
        (params.totalPages, params.firstRecord, params.lastRecord) mustBe (0, 0, 0)
      }
    }

    "when all records fit on one page" - {
      val params = PaginationParams(totalRecords = 5, pageSize = 10, pageNo = 1)

      "must have one page from the first record to the last" in {
        (params.totalPages, params.firstRecord, params.lastRecord) mustBe (1, 1, 5)
      }
    }

    "when records span multiple pages" - {

      "must compute totalPages by ceiling division" in {
        PaginationParams(totalRecords = 25, pageSize = 10, pageNo = 1).totalPages mustBe 3
      }

      "must compute the record range for a middle page" in {
        val params = PaginationParams(totalRecords = 25, pageSize = 10, pageNo = 2)

        (params.firstRecord, params.lastRecord) mustBe (11, 20)
      }

      "must cap lastRecord at totalRecords on a partial last page" in {
        val params = PaginationParams(totalRecords = 25, pageSize = 10, pageNo = 3)

        (params.firstRecord, params.lastRecord) mustBe (21, 25)
      }

      "must handle records dividing evenly by page size" in {
        val params = PaginationParams(totalRecords = 20, pageSize = 10, pageNo = 2)

        (params.totalPages, params.lastRecord) mustBe (2, 20)
      }
    }

    "isOutOfRange" - {
      "must be false when totalRecords is 0" in {
        PaginationParams(totalRecords = 0, pageSize = 10, pageNo = 1).isOutOfRange mustBe false
      }

      "must be false when pageNo is within range" in {
        PaginationParams(totalRecords = 25, pageSize = 10, pageNo = 2).isOutOfRange mustBe false
      }

      "must be false when pageNo equals totalPages" in {
        PaginationParams(totalRecords = 25, pageSize = 10, pageNo = 3).isOutOfRange mustBe false
      }

      "must be true when pageNo exceeds totalPages" in {
        PaginationParams(totalRecords = 25, pageSize = 10, pageNo = 4).isOutOfRange mustBe true
      }
    }
  }
}
