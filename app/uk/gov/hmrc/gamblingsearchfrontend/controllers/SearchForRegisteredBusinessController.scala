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

import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import uk.gov.hmrc.gamblingsearchfrontend.forms.PostcodeFormProvider
import uk.gov.hmrc.gamblingsearchfrontend.models.{PaginationParams, RegisteredBusiness}
import uk.gov.hmrc.gamblingsearchfrontend.views.html.SearchForRegisteredBusinessView
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController

import javax.inject.Inject

class SearchForRegisteredBusinessController @Inject() (
  override val messagesApi: MessagesApi,
  val controllerComponents: MessagesControllerComponents,
  formProvider: PostcodeFormProvider,
  view: SearchForRegisteredBusinessView
) extends FrontendBaseController
    with I18nSupport {

  private val form     = formProvider()
  private val pageSize = 10

  private val fakeResults: Map[String, Seq[RegisteredBusiness]] = Map(
    "G5 8NP" -> Seq(
      RegisteredBusiness("Business business (trading as betting 22)", "Springfield Quay, Glasgow, G5 8NP"),
      RegisteredBusiness("Business business", "123 Goodge street, Springfield Quay, Glasgow, G5 8NP"),
      RegisteredBusiness(
        "Gambling 232",
        "Suite 25, Riverside Industrial Estate, 31 Broad Street, Morriston, Glasgow, G5 8NP"
      )
    ),
    "G1 1AA" -> (1 to 25).map(i => RegisteredBusiness(s"Business $i", s"$i George Square, Glasgow, G1 1AA"))
  )

  def onPageLoad: Action[AnyContent] = Action { implicit request =>
    request.getQueryString("postcode") match {
      case None           => Ok(view(form))
      case Some(postcode) =>
        form
          .bind(Map("value" -> postcode))
          .fold(
            formWithErrors => BadRequest(view(formWithErrors)),
            validPostcode =>
              fakeResults.getOrElse(validPostcode.toUpperCase, Nil) match {
                case Nil     => Redirect(routes.PageNotFoundController.onPageLoad)
                case results =>
                  val requestedPage = request.getQueryString("page").flatMap(_.toIntOption).getOrElse(1)
                  val totalPages    = PaginationParams(results.size, pageSize, 1).totalPages
                  val pagination    = PaginationParams(results.size, pageSize, requestedPage.max(1).min(totalPages))
                  val pageResults   = results.slice(pagination.firstRecord - 1, pagination.lastRecord)

                  Ok(view(form.fill(validPostcode), pageResults, pagination))
              }
          )
    }
  }

  def onSubmit: Action[AnyContent] = Action { implicit request =>
    form
      .bindFromRequest()
      .fold(
        formWithErrors => BadRequest(view(formWithErrors)),
        postcode =>
          Redirect(routes.SearchForRegisteredBusinessController.onPageLoad.url, Map("postcode" -> Seq(postcode)))
      )
  }
}
