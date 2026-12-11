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

class SearchNoResultsControllerSpec extends AnyFreeSpec with Matchers with OptionValues with GuiceOneAppPerSuite {

  private val url = s"/gambling-search-frontend${routes.SearchNoResultsController.onPageLoad.url}"

  private def load(query: String): Future[Result] =
    route(app, FakeRequest(GET, s"$url$query")).value

  "SearchNoResults Controller" - {

    "onPageLoad" - {

      "must return OK and display the searched postcode" in {
        val result = load("?postcode=SW1A+1AA")

        status(result) mustBe OK

        val doc = Jsoup.parse(contentAsString(result))

        doc.select("h1").text mustBe "No results found"
        doc.select(".govuk-body").text must include("There are no businesses found for \"SW1A 1AA\".")
      }

      "must display the search again link" in {
        val result = load("?postcode=SW1A+1AA")

        status(result) mustBe OK

        val doc = Jsoup.parse(contentAsString(result))

        doc.select("a.govuk-link").eachText.toArray.toSeq.map(_.toString) must contain("Search again")
      }

      "must redirect to the search page when no postcode is provided" in {
        val result = load("")

        status(result) mustBe SEE_OTHER
        redirectLocation(result).value mustBe routes.SearchForRegisteredBusinessController.onPageLoad.url
      }
    }
  }
}