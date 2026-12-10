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
import play.api.test.FakeRequest
import play.api.test.Helpers.*

class PageNotFoundControllerSpec extends AnyFreeSpec with Matchers with OptionValues with GuiceOneAppPerSuite {

  "PageNotFound Controller" - {

    "must return OK and the correct view for a GET" in {
      val result = route(app, FakeRequest(GET, routes.PageNotFoundController.onPageLoad.url)).value

      status(result) mustBe OK

      val doc  = Jsoup.parse(contentAsString(result))
      val link = doc.select("#service-desk-link")

      doc.select("h1").text mustBe "Page not found"
      doc.select("p").text must include("If you typed the web address, check it is correct.")
      link.attr("href") mustBe "https://www.gov.uk/find-hmrc-contacts/technical-support-with-hmrc-online-services"
      link.attr("target") mustBe "_blank"
      link.attr("rel")     must include("noreferrer")
    }
  }
}
