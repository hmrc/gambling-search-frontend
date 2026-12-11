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

package uk.gov.hmrc.gamblingsearchfrontend.connectors

import com.github.tomakehurst.wiremock.client.WireMock.*
import org.scalatest.concurrent.{IntegrationPatience, ScalaFutures}
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.test.Helpers.*
import uk.gov.hmrc.gamblingsearchfrontend.models.{MGDBusinessSearch, MGDBusinessSearchItem}
import uk.gov.hmrc.http.test.WireMockSupport
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}

import java.time.LocalDate

class GamblingConnectorSpec
    extends AnyFreeSpec
    with Matchers
    with WireMockSupport
    with ScalaFutures
    with IntegrationPatience {

  implicit val hc: HeaderCarrier = HeaderCarrier()

  private val regime   = "mgd"
  private val postCode = "SW1A 1AA"
  private val pageSize = 10
  private val pageNo   = 1

  private val responseJson =
    """
      |{
      |  "items": [
      |    {
      |      "businessName": "Business business",
      |      "tradingName": "betting 22",
      |      "address": "Springfield Quay, Glasgow, SW1A 1AA"
      |    },
      |    {
      |      "businessName": "Business business",
      |      "address": "123 Goodge street, SW1A 1AA"
      |    }
      |  ],
      |  "totalRows": 26,
      |  "searchDate": "2026-12-09"
      |}
      |""".stripMargin

  private val expectedResponse = MGDBusinessSearch(
    items = Seq(
      MGDBusinessSearchItem(
        businessName = Some("Business business"),
        tradingName = Some("betting 22"),
        address = Some("Springfield Quay, Glasgow, SW1A 1AA")
      ),
      MGDBusinessSearchItem(
        businessName = Some("Business business"),
        tradingName = None,
        address = Some("123 Goodge street, SW1A 1AA")
      )
    ),
    totalRows = BigDecimal(26),
    searchDate = Some(LocalDate.of(2026, 12, 9))
  )

  private def buildApp() =
    new GuiceApplicationBuilder()
      .configure(
        "microservice.services.gambling.protocol" -> "http",
        "microservice.services.gambling.host"     -> wireMockHost,
        "microservice.services.gambling.port"     -> wireMockPort
      )
      .build()

  "GamblingConnector" - {

    "getMGDBusinessSearch" - {

      "must return a deserialized MGDBusinessSearch for a 200 response" in {
        stubFor(
          get(urlEqualTo(s"/gambling/registered-business/$regime/SW1A%201AA?pageSize=$pageSize&pageNo=$pageNo"))
            .willReturn(okJson(responseJson))
        )

        val app = buildApp()
        running(app) {
          val connector = app.injector.instanceOf[GamblingConnector]
          val result    = connector.getMGDBusinessSearch(regime, postCode, pageSize, pageNo).futureValue

          result mustEqual expectedResponse
        }
      }

      "must forward the correct regime and postcode in the URL" in {
        val otherPostCode = "TF1 5LU"

        stubFor(
          get(urlEqualTo(s"/gambling/registered-business/$regime/TF1%205LU?pageSize=$pageSize&pageNo=$pageNo"))
            .willReturn(okJson(responseJson))
        )

        val app = buildApp()
        running(app) {
          val connector = app.injector.instanceOf[GamblingConnector]
          val result    = connector.getMGDBusinessSearch(regime, otherPostCode, pageSize, pageNo).futureValue

          result mustEqual expectedResponse
        }
      }

      "must forward custom pageSize and pageNo query parameters" in {
        val customPageSize = 5
        val customPageNo   = 3

        stubFor(
          get(
            urlEqualTo(
              s"/gambling/registered-business/$regime/SW1A%201AA?pageSize=$customPageSize&pageNo=$customPageNo"
            )
          )
            .willReturn(okJson(responseJson))
        )

        val app = buildApp()
        running(app) {
          val connector = app.injector.instanceOf[GamblingConnector]
          val result    = connector.getMGDBusinessSearch(regime, postCode, customPageSize, customPageNo).futureValue

          result mustEqual expectedResponse
        }
      }

      "must deserialize a response when tradingName is missing" in {
        stubFor(
          get(urlEqualTo(s"/gambling/registered-business/$regime/SW1A%201AA?pageSize=$pageSize&pageNo=$pageNo"))
            .willReturn(okJson(responseJson))
        )

        val app = buildApp()
        running(app) {
          val connector = app.injector.instanceOf[GamblingConnector]
          val result    = connector.getMGDBusinessSearch(regime, postCode, pageSize, pageNo).futureValue

          result.items(1).tradingName mustBe None
          result.items.size mustBe 2
          result.totalRows mustBe BigDecimal(26)
        }
      }

      "must return an UpstreamErrorResponse for a 404 response" in {
        stubFor(
          get(urlEqualTo(s"/gambling/registered-business/$regime/SW1A%201AA?pageSize=$pageSize&pageNo=$pageNo"))
            .willReturn(
              aResponse()
                .withStatus(NOT_FOUND)
                .withHeader("Content-Type", "application/json")
                .withBody(
                  """{
                    |  "code": "NOT_FOUND",
                    |  "message": "No registered businesses found for the given postcode"
                    |}""".stripMargin
                )
            )
        )

        val app = buildApp()
        running(app) {
          val connector = app.injector.instanceOf[GamblingConnector]
          val result    = connector.getMGDBusinessSearch(regime, postCode, pageSize, pageNo).failed.futureValue

          result mustBe a[UpstreamErrorResponse]
          result.asInstanceOf[UpstreamErrorResponse].statusCode mustBe NOT_FOUND
        }
      }

      "must return an UpstreamErrorResponse for a 500 response" in {
        stubFor(
          get(urlEqualTo(s"/gambling/registered-business/$regime/SW1A%201AA?pageSize=$pageSize&pageNo=$pageNo"))
            .willReturn(
              aResponse()
                .withStatus(INTERNAL_SERVER_ERROR)
                .withHeader("Content-Type", "application/json")
                .withBody(
                  """{
                    |  "code": "UNEXPECTED_ERROR",
                    |  "message": "Unexpected error occurred"
                    |}""".stripMargin
                )
            )
        )

        val app = buildApp()
        running(app) {
          val connector = app.injector.instanceOf[GamblingConnector]
          val result    = connector.getMGDBusinessSearch(regime, postCode, pageSize, pageNo).failed.futureValue

          result mustBe a[UpstreamErrorResponse]
          result.asInstanceOf[UpstreamErrorResponse].statusCode mustBe INTERNAL_SERVER_ERROR
        }
      }
    }
  }
}
