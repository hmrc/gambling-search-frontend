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
import org.scalatest.OptionValues
import org.scalatest.freespec.AnyFreeSpec
import org.scalatest.matchers.must.Matchers
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.mvc.Result
import play.api.test.FakeRequest
import play.api.test.Helpers.*

import scala.concurrent.Future

class SearchForRegisteredBusinessControllerSpec
    extends AnyFreeSpec
    with Matchers
    with OptionValues
    with GuiceOneAppPerSuite {

  private val url = routes.SearchForRegisteredBusinessController.onPageLoad.url

  private def load(query: String): Future[Result] =
    route(app, FakeRequest(GET, s"$url$query")).value

  private def search(postcode: String): Future[Result] =
    route(app, FakeRequest(POST, url).withFormUrlEncodedBody("value" -> postcode)).value

  private def rowNames(result: Future[Result]): Seq[String] =
    Jsoup.parse(contentAsString(result)).select("table tbody tr td:first-child").eachText.toArray.toSeq.map(_.toString)

  "SearchForRegisteredBusiness Controller" - {

    "onPageLoad" - {

      "must return OK with the search box and no results when there is no postcode" in {
        val result = load("")

        status(result) mustBe OK

        val doc = Jsoup.parse(contentAsString(result))
        doc.select("input#value").size mustBe 1
        doc.select("table").size mustBe 0
      }

      "must return OK with the results for a matching postcode, ignoring case" in {
        val result = load("?postcode=g5+8np")

        status(result) mustBe OK
        rowNames(result) mustBe Seq("Business business (trading as betting 22)", "Business business", "Gambling 232")

        val doc = Jsoup.parse(contentAsString(result))
        doc.select(".govuk-pagination").size mustBe 0
        doc.select("input#value").attr("value") mustBe "G5 8NP"
      }

      "must show the first 10 of 25 results on page 1 with pagination" in {
        val result = load("?postcode=G1+1AA")

        status(result) mustBe OK
        rowNames(result) mustBe (1 to 10).map(i => s"Business $i")

        val doc = Jsoup.parse(contentAsString(result))
        doc.select("#results-count").text mustBe "Displaying 1 to 10 of 25 records"
        doc.select(".govuk-pagination__item").size mustBe 3
      }

      "must show the requested page" in {
        val result = load("?postcode=G1+1AA&page=3")

        rowNames(result) mustBe (21 to 25).map(i => s"Business $i")
        Jsoup.parse(contentAsString(result)).select("#results-count").text mustBe "Displaying 21 to 25 of 25 records"
      }

      "must show the last page when the page is past the end" in {
        rowNames(load("?postcode=G1+1AA&page=99")) mustBe (21 to 25).map(i => s"Business $i")
      }

      "must show the first page when the page is below 1 or not a number" in {
        rowNames(load("?postcode=G1+1AA&page=0")) mustBe (1 to 10).map(i => s"Business $i")
        rowNames(load("?postcode=G1+1AA&page=abc")) mustBe (1 to 10).map(i => s"Business $i")
      }

      "must redirect to page not found when no businesses are found" in {
        val result = load("?postcode=SW1A+1AA")

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe routes.PageNotFoundController.onPageLoad.url
      }

      "must return BAD_REQUEST with the invalid error for a badly formatted postcode" in {
        val result = load("?postcode=NOTAPOSTCODE")

        status(result) mustBe BAD_REQUEST
        Jsoup.parse(contentAsString(result)).select(".govuk-error-summary").text must include(
          "Enter a postcode in the correct format"
        )
      }
    }

    "onSubmit" - {

      "must redirect to onPageLoad with the normalised postcode when a valid postcode is submitted" in {
        val result = search("  G1   1AA ")

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe s"$url?postcode=G1+1AA"
      }

      "must return BAD_REQUEST with the required error when the postcode is empty" in {
        val result = search("")

        status(result) mustBe BAD_REQUEST
        Jsoup.parse(contentAsString(result)).select(".govuk-error-summary").text must include(
          "Enter postcode"
        )
      }

      "must return BAD_REQUEST with the invalid error when the postcode is badly formatted" in {
        val result = search("NOTAPOSTCODE")

        status(result) mustBe BAD_REQUEST
        Jsoup.parse(contentAsString(result)).select(".govuk-error-summary").text must include(
          "Enter a postcode in the correct format"
        )
      }
    }
  }
}
