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

package uk.gov.hmrc.gamblingsearchfrontend.controllers

import org.jsoup.Jsoup
import org.mockito.ArgumentMatchers.{any, eq as eqTo}
import org.mockito.Mockito.*
import org.scalatest.{BeforeAndAfterEach, OptionValues}
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.mockito.MockitoSugar
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.Application
import play.api.inject.bind
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.mvc.Result
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import uk.gov.hmrc.gamblingsearchfrontend.models.{MGDBusinessSearch, MGDBusinessSearchItem}
import uk.gov.hmrc.gamblingsearchfrontend.services.GamblingService
import uk.gov.hmrc.http.{HeaderCarrier, UpstreamErrorResponse}
import scala.concurrent.Future

class SearchForRegisteredBusinessControllerSpec
    extends AnyFreeSpec
    with Matchers
    with OptionValues
    with GuiceOneAppPerSuite
    with MockitoSugar
    with BeforeAndAfterEach {

  private val mockGamblingService = mock[GamblingService]

  override def fakeApplication(): Application =
    new GuiceApplicationBuilder()
      .overrides(
        bind[GamblingService].toInstance(mockGamblingService)
      )
      .build()

  override def beforeEach(): Unit = {
    super.beforeEach()
    org.mockito.Mockito.reset(mockGamblingService)
  }

  private lazy val url =
    routes.SearchForRegisteredBusinessController.onPageLoad().url

  private val matchingBusinesses = MGDBusinessSearch(
    items = Seq(
      MGDBusinessSearchItem(
        businessName = Some("Business business"),
        tradingName = Some("betting 22"),
        address = Some("Springfield Quay, Glasgow, G5 8NP")
      ),
      MGDBusinessSearchItem(
        businessName = Some("Business business"),
        tradingName = None,
        address = Some("123 Goodge street, Springfield Quay, Glasgow, G5 8NP")
      ),
      MGDBusinessSearchItem(
        businessName = Some("Gambling 232"),
        tradingName = None,
        address = Some("Suite 25, Riverside Industrial Estate, 31 Broad Street, Morriston, Glasgow, G5 8NP")
      )
    ),
    totalRows = BigDecimal(3),
    searchDate = None
  )

  private def paginatedBusinesses(
    from: Int,
    to: Int
  ): MGDBusinessSearch =
    MGDBusinessSearch(
      items = (from to to).map { i =>
        MGDBusinessSearchItem(
          businessName = Some(s"Business $i"),
          tradingName = None,
          address = Some(s"$i George Square, Glasgow, G1 1AA")
        )
      },
      totalRows = BigDecimal(25),
      searchDate = None
    )

  private def load(query: String): Future[Result]      = route(app, FakeRequest(GET, s"$url$query")).value
  private def search(postcode: String): Future[Result] =
    route(app, FakeRequest(POST, url).withFormUrlEncodedBody("value" -> postcode)).value

  private def rowNames(result: Future[Result]): Seq[String] =
    Jsoup
      .parse(contentAsString(result))
      .select("table tbody tr td:first-child")
      .eachText
      .toArray
      .toSeq
      .map(_.toString)

  "SearchForRegisteredBusiness Controller" - {
    "onPageLoad" - {
      "must return OK with the search box and no results when there is no postcode" in {
        val result = load("")

        status(result) mustBe OK
        val doc = Jsoup.parse(contentAsString(result))
        doc.select("input#value").size mustBe 1
        doc.select("table").size mustBe 0

        verifyNoInteractions(mockGamblingService)
      }

      "must return OK with the results for a matching postcode, ignoring case" in {
        when(
          mockGamblingService.getMGDBusinessSearch(eqTo("mgd"), eqTo("G5 8NP"), eqTo(10), eqTo(1))(using
            any[HeaderCarrier]()
          )
        ).thenReturn(Future.successful(matchingBusinesses))

        val result = load("?postcode=g5+8np")
        status(result) mustBe OK
        rowNames(result) mustBe Seq(
          "Business business (trading as betting 22)",
          "Business business",
          "Gambling 232"
        )
        Jsoup.parse(contentAsString(result)).select(".govuk-pagination").size mustBe 0
      }

      "must show the first 10 of 25 results on page 1 with pagination" in {
        when(
          mockGamblingService.getMGDBusinessSearch(eqTo("mgd"), eqTo("G1 1AA"), eqTo(10), eqTo(1))(using
            any[HeaderCarrier]()
          )
        ).thenReturn(Future.successful(paginatedBusinesses(1, 10)))

        val result = load("?postcode=G1+1AA")
        status(result) mustBe OK
        rowNames(result) mustBe (1 to 10).map(i => s"Business $i")

        val doc = Jsoup.parse(contentAsString(result))
        doc.select("#results-count").text mustBe "Displaying 1 to 10 of 25 records"
        doc.select(".govuk-pagination__item").size mustBe 3
      }

      "must show the requested page" in {
        when(
          mockGamblingService.getMGDBusinessSearch(eqTo("mgd"), eqTo("G1 1AA"), eqTo(10), eqTo(3))(using
            any[HeaderCarrier]()
          )
        ).thenReturn(Future.successful(paginatedBusinesses(21, 25)))

        val result = load("?postcode=G1+1AA&page=3")
        status(result) mustBe OK
        rowNames(result) mustBe (21 to 25).map(i => s"Business $i")

        Jsoup.parse(contentAsString(result)).select("#results-count").text mustBe "Displaying 21 to 25 of 25 records"
      }

      "must redirect to the last available page when the requested page is beyond the total number of pages" in {
        when(
          mockGamblingService.getMGDBusinessSearch(eqTo("mgd"), eqTo("G1 1AA"), eqTo(10), eqTo(99))(using
            any[HeaderCarrier]()
          )
        ).thenReturn(
          Future.successful(
            MGDBusinessSearch(items = Seq.empty, totalRows = BigDecimal(25), searchDate = None)
          )
        )

        val result = load("?postcode=G1+1AA&page=99")
        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe
          routes.SearchForRegisteredBusinessController.onPageLoad(Some("G1 1AA"), 3).url
      }

      "must redirect to no results found when a page within the total number of pages returns no results" in {
        when(
          mockGamblingService.getMGDBusinessSearch(eqTo("mgd"), eqTo("G1 1AA"), eqTo(10), eqTo(3))(using
            any[HeaderCarrier]()
          )
        ).thenReturn(
          Future.successful(
            MGDBusinessSearch(items = Seq.empty, totalRows = BigDecimal(25), searchDate = None)
          )
        )

        val result = load("?postcode=G1+1AA&page=3")
        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe routes.SearchNoResultsController.onPageLoad(Some("G1 1AA")).url
      }

      "must redirect to the first page when the requested page is below 1" in {
        val result = load("?postcode=G1+1AA&page=0")

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe routes.SearchForRegisteredBusinessController
          .onPageLoad(Some("G1 1AA"))
          .url
        verifyNoInteractions(mockGamblingService)
      }

      "must return BAD_REQUEST when the requested page is not a number" in {
        status(load("?postcode=G1+1AA&page=abc")) mustBe BAD_REQUEST
        verifyNoInteractions(mockGamblingService)
      }

      "must redirect to no results found with the postcode when no businesses are found" in {
        when(
          mockGamblingService.getMGDBusinessSearch(eqTo("mgd"), eqTo("SW1A 1AA"), eqTo(10), eqTo(1))(using
            any[HeaderCarrier]()
          )
        ).thenReturn(
          Future.successful(MGDBusinessSearch(items = Seq.empty, totalRows = BigDecimal(0), searchDate = None))
        )
        val result = load("?postcode=SW1A+1AA")
        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe routes.SearchNoResultsController.onPageLoad(Some("SW1A 1AA")).url
      }

      "must redirect to no results found when the backend returns NOT_FOUND" in {
        when(
          mockGamblingService.getMGDBusinessSearch(eqTo("mgd"), eqTo("SW1A 1AA"), eqTo(10), eqTo(1))(using
            any[HeaderCarrier]()
          )
        ).thenReturn(
          Future.failed(
            UpstreamErrorResponse(
              "No registered business found for the given postcode",
              NOT_FOUND
            )
          )
        )

        val result = load("?postcode=SW1A+1AA")

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe routes.SearchNoResultsController.onPageLoad(Some("SW1A 1AA")).url
      }


      "must return BAD_REQUEST with the invalid error for a badly formatted postcode" in {
        val result = load("?postcode=NOTAPOSTCODE")
        status(result) mustBe BAD_REQUEST
        Jsoup.parse(contentAsString(result)).select(".govuk-error-summary").text must include(
          "Enter a postcode in the correct format"
        )
        verifyNoInteractions(mockGamblingService)
      }
    }

    "onSubmit" - {
      "must redirect to onPageLoad with the normalised postcode when a valid postcode is submitted" in {
        val result = search("  G1   1AA ")
        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe s"$url?postcode=G1+1AA"
        verifyNoInteractions(mockGamblingService)
      }

      "must return BAD_REQUEST with the required error when the postcode is empty" in {
        val result = search("")

        status(result) mustBe BAD_REQUEST
        Jsoup.parse(contentAsString(result)).select(".govuk-error-summary").text must include("Enter postcode")
        verifyNoInteractions(mockGamblingService)
      }

      "must return BAD_REQUEST with the invalid error when the postcode is badly formatted" in {

        val result = search("NOTAPOSTCODE")
        status(result) mustBe BAD_REQUEST

        Jsoup
          .parse(contentAsString(result))
          .select(".govuk-error-summary")
          .text must include("Enter a postcode in the correct format")
        verifyNoInteractions(mockGamblingService)
      }

      "must display the trading name when business name is missing" in {
        val response = MGDBusinessSearch(
          items = Seq(
            MGDBusinessSearchItem(
              businessName = None,
              tradingName = Some("betting 22"),
              address = Some("Springfield Quay, Glasgow, G5 8NP")
            )
          ),
          totalRows = BigDecimal(1),
          searchDate = None
        )
        when(
          mockGamblingService.getMGDBusinessSearch(eqTo("mgd"), eqTo("G5 8NP"), eqTo(10), eqTo(1))(using
            any[HeaderCarrier]()
          )
        ).thenReturn(Future.successful(response))
        val result   = load("?postcode=G5+8NP")
        status(result) mustBe OK
        rowNames(result) mustBe Seq("betting 22")
      }

      "must display empty values when business name, trading name and address are missing" in {
        val response = MGDBusinessSearch(
          items = Seq(MGDBusinessSearchItem(businessName = None, tradingName = None, address = None)),
          totalRows = BigDecimal(1),
          searchDate = None
        )
        when(
          mockGamblingService.getMGDBusinessSearch(eqTo("mgd"), eqTo("G5 8NP"), eqTo(10), eqTo(1))(using
            any[HeaderCarrier]()
          )
        ).thenReturn(Future.successful(response))
        val result   = load("?postcode=G5+8NP")
        status(result) mustBe OK
        val doc      = Jsoup.parse(contentAsString(result))
        doc.select("table tbody tr").size mustBe 1
        doc.select("table tbody tr td:first-child").text mustBe ""
        doc.select("table tbody tr td:nth-child(2)").text mustBe ""
      }

    }
  }
}
