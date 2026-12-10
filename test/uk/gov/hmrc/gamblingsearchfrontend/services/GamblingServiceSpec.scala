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

package uk.gov.hmrc.gamblingsearchfrontend.services

import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.mockito.MockitoSugar
import uk.gov.hmrc.gamblingsearchfrontend.connectors.GamblingConnector
import uk.gov.hmrc.gamblingsearchfrontend.models.{MGDBusinessSearch, MGDBusinessSearchItem}
import uk.gov.hmrc.http.HeaderCarrier

import java.time.LocalDate
import scala.concurrent.Future

class GamblingServiceSpec extends AnyFreeSpec with Matchers with MockitoSugar with ScalaFutures {

  implicit val hc: HeaderCarrier = HeaderCarrier()

  private val regime   = "mgd"
  private val postCode = "SW1A 1AA"
  private val pageSize = 10
  private val pageNo   = 1

  private val businessSearchResponse = MGDBusinessSearch(
    items = Seq(
      MGDBusinessSearchItem(
        businessName = Some("Business business"),
        tradingName = Some("betting 22"),
        address = Some("Business address, SW1A 1AA")
      )
    ),
    totalRows = BigDecimal(26),
    searchDate = Some(LocalDate.of(2026, 12, 9))
  )

  "GamblingService" - {

    "getMGDBusinessSearch" - {

      "must delegate to the connector with the correct arguments and return its result" in {
        val mockConnector = mock[GamblingConnector]

        when(
          mockConnector.getMGDBusinessSearch(
            eqTo(regime),
            eqTo(postCode),
            eqTo(pageSize),
            eqTo(pageNo)
          )(using any[HeaderCarrier]())
        )
          .thenReturn(Future.successful(businessSearchResponse))

        val service = new GamblingService(mockConnector)
        val result  = service.getMGDBusinessSearch(regime, postCode, pageSize, pageNo).futureValue

        result mustEqual businessSearchResponse
      }

      "must delegate with the correct postcode when a different postcode is provided" in {
        val mockConnector = mock[GamblingConnector]
        val otherPostCode = "TF1 5LU"

        when(
          mockConnector.getMGDBusinessSearch(
            eqTo(regime),
            eqTo(otherPostCode),
            eqTo(pageSize),
            eqTo(pageNo)
          )(using any[HeaderCarrier]())
        )
          .thenReturn(Future.successful(businessSearchResponse))

        val service = new GamblingService(mockConnector)
        val result  = service.getMGDBusinessSearch(regime, otherPostCode, pageSize, pageNo).futureValue

        result mustEqual businessSearchResponse
      }

      "must delegate with custom pagination parameters" in {
        val mockConnector  = mock[GamblingConnector]
        val customPageSize = 5
        val customPageNo   = 3

        when(
          mockConnector.getMGDBusinessSearch(
            eqTo(regime),
            eqTo(postCode),
            eqTo(customPageSize),
            eqTo(customPageNo)
          )(using any[HeaderCarrier]())
        )
          .thenReturn(Future.successful(businessSearchResponse))

        val service = new GamblingService(mockConnector)
        val result  = service.getMGDBusinessSearch(regime, postCode, customPageSize, customPageNo).futureValue

        result mustEqual businessSearchResponse
      }

      "must propagate failures from the connector" in {
        val mockConnector = mock[GamblingConnector]
        val exception     = new RuntimeException("upstream failure")

        when(
          mockConnector.getMGDBusinessSearch(
            eqTo(regime),
            eqTo(postCode),
            eqTo(pageSize),
            eqTo(pageNo)
          )(using any[HeaderCarrier]())
        )
          .thenReturn(Future.failed(exception))

        val service = new GamblingService(mockConnector)
        val result  = service.getMGDBusinessSearch(regime, postCode, pageSize, pageNo).failed.futureValue

        result mustEqual exception
      }
    }
  }
}
